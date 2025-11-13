package emk.orders.example.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import emk.orders.example.exceptions.CustomException;
import emk.orders.example.exceptions.ExceptionCode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class DataMapping {

    static ObjectMapper objectMapper = new ObjectMapper();

    public static <T> T parseObjectStr(String objStr, Class<T> outPutClass) {
        try {
            return objectMapper.readValue(objStr, outPutClass);
        } catch (JsonProcessingException e) {
            throw new CustomException(e.getMessage(), ExceptionCode.PARSING);
        }
    }

    public static <T> String writeObjAsStr(T obj) {
        String objStr;
        try {
            objStr = objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new CustomException(e.getMessage(), ExceptionCode.PARSING);
        }
        return objStr;
    }

}
