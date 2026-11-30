package vn.rikkei.cinemabox.common;

/** Tham số đầu vào sai (không phải lỗi validate body). -> 400 BAD_REQUEST */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
