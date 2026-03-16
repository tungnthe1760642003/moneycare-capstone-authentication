package core.common.identity.authentication.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import core.common.identity.authentication.security.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class ResponseUtils {

    private static final ObjectMapper mapper = new ObjectMapper(); // Chỉ tạo 1 lần để tái sử dụng

    /**
     * Gửi lỗi dưới dạng JSON response.
     *
     * @param httpResponse Response object của servlet
     * @param status       HTTP status code
     * @param message      Message lỗi trả về
     * @throws IOException Nếu có lỗi khi ghi dữ liệu vào response
     */
    public static void sendErrorResponse(HttpServletResponse httpResponse, int status, String message) throws IOException {
        ErrorResponse error = new ErrorResponse(status, message);

        // Set thông tin HTTP response
        httpResponse.setStatus(status);
        httpResponse.setContentType("application/json");
        httpResponse.setCharacterEncoding("UTF-8");
        // Đăng ký JavaTimeModule để hỗ trợ kiểu dữ liệu của Java 8
        mapper.registerModule(new JavaTimeModule());
        // Đảm bảo Jackson sử dụng định dạng phù hợp cho Instant
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // Chuyển đổi object ErrorResponse thành JSON và ghi vào response
        httpResponse.getWriter().write(mapper.writeValueAsString(error));
    }
}
