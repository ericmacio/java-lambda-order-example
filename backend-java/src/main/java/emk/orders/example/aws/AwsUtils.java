package emk.orders.example.aws;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import emk.orders.example.model.ServerResponse;
import emk.orders.example.exceptions.CustomException;
import emk.orders.example.exceptions.ExceptionCode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AwsUtils {

    private final static Logger LOGGER = LoggerFactory.getLogger(AwsUtils.class);

    public static APIGatewayV2HTTPResponse createApiGatewayV2HTTPResponse(int statusCode, ServerResponse serverResponse) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        return APIGatewayV2HTTPResponse.builder()
                .withHeaders(Map.of("Content-Type", "application/json"))
                .withStatusCode(statusCode)
                .withBody(gson.toJson(serverResponse))
                .build();
    }

    public static APIGatewayV2HTTPResponse createErrorResponse(String error) {
        return createApiGatewayV2HTTPResponse(
                400,
                new ServerResponse(400, null, error)
        );
    }

    public static S3Client getS3Client(String region) {
        return S3Client.builder()
                .region(Region.of(region))
                .build();
    }

    public static void writeDataInS3(S3Client s3Client, String bucketName, String key, byte[] content) {
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            // Convert the content to bytes and upload to S3
            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
        } catch (S3Exception e) {
            throw new CustomException(
                    "Failed to write data to S3: " + e.awsErrorDetails().errorMessage(),
                    ExceptionCode.S3_WRITE);
        }
    }

    public static String readDataFromS3(S3Client s3Client, String bucketName, String key) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            ResponseInputStream<GetObjectResponse> s3objectResponse = s3Client.getObject(getObjectRequest);
            return new BufferedReader(new InputStreamReader(s3objectResponse))
                    .lines()
                    .collect(Collectors.joining());
        } catch (S3Exception e) {
            throw new CustomException(
                    "Failed to read data from S3: " + e.awsErrorDetails().errorMessage(),
                    ExceptionCode.S3_READ);
        }
    }

    public static List<S3Object> listObjectsFromS3(S3Client s3Client, String bucketName, String key) {

        ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(key)
                .build();
        ListObjectsV2Response listObjectsV2Response = s3Client.listObjectsV2(listObjectsV2Request);

        return listObjectsV2Response.contents();
    }

    public static  List<S3Object> listAllObjectsInBucket(S3Client s3Client, String bucketName, String key) {

        List<S3Object> contents = new ArrayList<>();
        String nextContinuationToken = null;

        do {
            ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix(key)
                    .continuationToken(nextContinuationToken);

            ListObjectsV2Response response = s3Client.listObjectsV2(requestBuilder.build());
            contents.addAll(response.contents());
            nextContinuationToken = response.nextContinuationToken();

        } while (nextContinuationToken != null);

        return contents;
    }
}
