package emk.orders.example;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.s3.S3Client;
import java.util.Optional;

import emk.orders.example.aws.AwsUtils;
import emk.orders.example.model.ServerResponse;
import emk.orders.example.exceptions.CustomException;
import emk.orders.example.exceptions.ExceptionCode;


/**
 * Lambda handler
 */
public class LambdaHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(LambdaHandler.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private final static String S3_BUCKET = Optional
            .ofNullable(System.getenv("S3_BUCKET"))
            .orElseThrow(() -> new CustomException("S3_BUCKET environment variable is not set", ExceptionCode.ENV));
    private static S3Client s3Client;

    static {
        getS3Client();
        LOGGER.info("Static data initialization: {}", dataOk() ? "OK" : "FAILED");
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        if (initDone()) {
            String responseMsg = String.format("Successfully reached basic lambda handler. S3 bucket %s", S3_BUCKET);
            ServerResponse serverResponse = new ServerResponse(200, responseMsg, null);
            // Send response back to the client
            LOGGER.info("responseMsg: {}", responseMsg);
            return AwsUtils.createApiGatewayV2HTTPResponse(200, serverResponse);
        } else {
            return AwsUtils.createErrorResponse("Cannot initialize data");
        }
    }

    private static void getS3Client() {
        if(s3Client == null) {
            s3Client = AwsUtils.getS3Client(REGION);
            if (s3Client != null) {
                LOGGER.error("S3Client created");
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