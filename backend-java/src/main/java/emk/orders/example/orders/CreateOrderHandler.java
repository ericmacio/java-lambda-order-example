package emk.orders.example.orders;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.s3.S3Client;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import emk.orders.example.aws.AwsUtils;
import emk.orders.example.model.Order;
import emk.orders.example.model.ServerResponse;
import emk.orders.example.exceptions.CustomException;
import emk.orders.example.exceptions.ExceptionCode;
import emk.orders.example.util.DataMapping;


/**
 * Lambda handler for processing orders and storing receipts in S3.
 */
public class CreateOrderHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(CreateOrderHandler.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private static S3Client s3Client;

    static {
        getS3Client();
        LOGGER.info("Static data initialization: {}", dataOk() ? "OK" : "FAILED");
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

        if (initDone()) {

            try {
                String s3Bucket = Optional.ofNullable(System.getenv("S3_BUCKET"))
                        .orElseThrow(() -> new CustomException("S3_BUCKET environment variable is not set", ExceptionCode.ENV));
                // Get order from request body
                Order order = DataMapping.parseObjectStr(event.getBody(), Order.class);
                LOGGER.info("Order: {}", order);

                // Create the key destination
                String key = "receipts/" + order.orderId() + ".txt";

                // Upload the receipt to S3
                AwsUtils.writeDataInS3(s3Client, s3Bucket, key, DataMapping.writeObjAsStr(order).getBytes(StandardCharsets.UTF_8));

                // Send response back to the client
                String responseMsg = String.format("Successfully processed order %s", order.orderId());
                ServerResponse serverResponse = new ServerResponse(200, responseMsg, null);
                LOGGER.info("{} and stored receipt in S3 bucket {} ", responseMsg, s3Bucket);
                return AwsUtils.createApiGatewayV2HTTPResponse(200, serverResponse);

            } catch (CustomException e) {
                LOGGER.error("ERROR: Exception: {}", e.getMessage());
                return AwsUtils.createErrorResponse("Exception: Failed to process order: " + e.getMessage());
            }

        } else {
            LOGGER.error("ERROR: Cannot initialize data");
            return AwsUtils.createErrorResponse("Cannot initialize data");
        }
    }

    private static void getS3Client() {
        if(s3Client == null) {
            s3Client = AwsUtils.getS3Client(REGION);
            if (s3Client != null) {
                LOGGER.info("S3Client created");
            } else {
                LOGGER.error("ERROR: S3Client creation failed");
            }
        }
    }

    private static boolean dataOk() {
        return s3Client != null;
    }

    private static boolean initDone() {
        int nbRetry = 0;
        int maxRetry = 3;
        while (!dataOk() && nbRetry++ < maxRetry) {
            //We lost some data. Try to reinitialize
            getS3Client();
        }
        if (nbRetry == 0) {
            LOGGER.info("Initialization OK");
        } else {
            LOGGER.info("nbRetry: {}", nbRetry);
        }
        return dataOk();
    }

}