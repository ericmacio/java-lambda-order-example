package emk.orders.example.orders;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import emk.orders.example.aws.AwsUtils;
import emk.orders.example.exceptions.CustomException;
import emk.orders.example.exceptions.ExceptionCode;
import emk.orders.example.model.Order;
import emk.orders.example.model.ServerResponse;
import emk.orders.example.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.List;
import java.util.Optional;


/**
 * Lambda handler for processing orders and storing receipts in S3.
 */
public class GetOrdersHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(GetOrdersHandler.class);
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

                String orderId = null;
                if(event.getPathParameters() != null) {
                    // Get orderId from request body
                    orderId = event.getPathParameters().get("id");
                    LOGGER.info("orderId: {}", orderId);
                }

                ServerResponse serverResponse;
                if(orderId != null) {
                    // Create the key destination
                    String key = "receipts/" + orderId + ".txt";
                    // Download the receipt from S3
                    String orderStr = AwsUtils.readDataFromS3(s3Client, s3Bucket, key);
                    Order order = DataMapping.parseObjectStr(orderStr, Order.class);
                    // Build response message
                    LOGGER.info("Successfully get order {} and stored receipt in S3 bucket {} ", order.orderId(), s3Bucket);
                    serverResponse = new ServerResponse(200, order.toString(), null);
                } else {
                    // Create the key destination
                    String key = "receipts/";

                    //Get all object from S3
                    List<S3Object> listS3Objects = AwsUtils.listAllObjectsInBucket(s3Client, s3Bucket, key);

                    // Create orders list
                    List<Order> orders = listS3Objects.stream()
                            .filter(s3Obj -> !s3Obj.key().equals(key))
                            .map(s3Object -> DataMapping.parseObjectStr(AwsUtils.readDataFromS3(s3Client, s3Bucket, s3Object.key()), Order.class))
                            .toList();
                    orders.forEach(s3Obj -> LOGGER.info("Object: {}", orders));

                    // Build response message
                    LOGGER.info("Successfully get orders");
                    serverResponse = new ServerResponse(200, orders.toString(), null);
                }

                // Send response back to the client
                return AwsUtils.createApiGatewayV2HTTPResponse(200, serverResponse);

            } catch (CustomException e) {
                LOGGER.error("ERROR: Exception: {}", e.getMessage());
                return AwsUtils.createErrorResponse("Exception: Failed to process order: " + e.getErrorCode()
                        + ". " + e.getMessage());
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