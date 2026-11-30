package vn.rikkei.cinemabox.booking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateBookingRequest(
        @NotNull(message = "customerId là bắt buộc")
        Long customerId,

        @NotNull(message = "showtimeId là bắt buộc")
        Long showtimeId,

        @NotNull(message = "quantity là bắt buộc")
        @Min(value = 1, message = "Mỗi lần đặt từ 1 đến 8 vé")
        @Max(value = 8, message = "Mỗi lần đặt từ 1 đến 8 vé")
        Integer quantity) {
}
