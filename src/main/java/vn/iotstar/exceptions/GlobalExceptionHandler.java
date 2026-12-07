package vn.iotstar.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import jakarta.validation.ConstraintViolationException;
import vn.iotstar.models.Response;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(StorageFileNotFoundException.class)
    public ResponseEntity<Response> handleFileNotFound(StorageFileNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new Response(false, ex.getMessage(), null));
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<Response> handleStorageException(StorageException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, ex.getMessage(), null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Response> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new Response(false, "Kích thước tệp tải lên vượt quá giới hạn cho phép (tối đa 10MB).", null));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Response> handleMissingParam(MissingServletRequestParameterException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, "Thiếu tham số bắt buộc: " + ex.getParameterName(), null));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Response> handleMissingPart(MissingServletRequestPartException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, "Thiếu phần dữ liệu tải lên: " + ex.getRequestPartName(), null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Response> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, "Giá trị tham số '" + ex.getName() + "' không đúng định dạng.", null));
    }

    @ExceptionHandler({ConstraintViolationException.class, IllegalArgumentException.class})
    public ResponseEntity<Response> handleValidationErrors(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, "Dữ liệu đầu vào không hợp lệ.", null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Response> handleDataIntegrity(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Response(false, "Dữ liệu vi phạm ràng buộc cơ sở dữ liệu (trùng lặp hoặc vượt độ dài cho phép).", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Response> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new Response(false, "Phương thức HTTP không được hỗ trợ cho đường dẫn này.", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response> handleUnexpected(Exception ex) {
        log.error("Unhandled exception in REST API", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new Response(false, "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.", null));
    }
}
