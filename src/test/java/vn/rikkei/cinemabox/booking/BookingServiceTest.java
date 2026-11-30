package vn.rikkei.cinemabox.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import vn.rikkei.cinemabox.common.BusinessException;
import vn.rikkei.cinemabox.payment.PaymentFailedException;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

/**
 * Test tầng service cho các tình huống khó. Dùng dữ liệu mẫu trong data.sql.
 * Mỗi test dùng một suất chiếu riêng nên không ảnh hưởng nhau.
 * Lớp test KHÔNG gắn @Transactional: mỗi lần gọi service là một transaction thật, giống khi chạy ứng dụng.
 */
@SpringBootTest
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private int seats(long showtimeId) {
        return showtimeRepository.findById(showtimeId).orElseThrow().getAvailableSeats();
    }

    @Test
    void datVeHopLe_truGheVaLuuBooking() {
        int before = seats(9);
        BookingResponse res = bookingService.create(new CreateBookingRequest(2L, 9L, 2));

        assertThat(res.status()).isEqualTo("CONFIRMED");
        assertThat(res.totalAmount()).isEqualTo(160_000L);
        assertThat(res.paymentRef()).startsWith("PAY-");
        assertThat(seats(9)).isEqualTo(before - 2);
        assertThat(bookingRepository.findById(res.id())).isPresent();
    }

    @Test
    void khachGold_duocGiam15PhanTram() {
        BookingResponse res = bookingService.create(new CreateBookingRequest(1L, 5L, 2));
        assertThat(res.totalAmount()).isEqualTo(127_500L); // 75.000 x 2 x 85%
    }

    @Test
    void khongDuGhe_bao409_vaKhongDoiDuLieu() {
        long bookingsBefore = bookingRepository.count();

        assertThatThrownBy(() -> bookingService.create(new CreateBookingRequest(2L, 10L, 1)))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("NOT_ENOUGH_SEATS");

        assertThat(seats(10)).isZero();
        assertThat(bookingRepository.count()).isEqualTo(bookingsBefore);
    }

    @Test
    void thanhToanLoi_hoanTacGheVaKhongLuuBooking() {
        int before = seats(14);
        long bookingsBefore = bookingRepository.count();

        // 250.000 x 5 = 1.250.000 > hạn mức 1.000.000 -> cổng thanh toán từ chối
        assertThatThrownBy(() -> bookingService.create(new CreateBookingRequest(2L, 14L, 5)))
                .isInstanceOf(PaymentFailedException.class);

        assertThat(seats(14)).isEqualTo(before);
        assertThat(bookingRepository.count()).isEqualTo(bookingsBefore);
    }

    @Test
    void dongThoi_khongBanVuotSoGhe() throws Exception {
        int before = seats(7); // 8 ghế trong data.sql
        int requests = 20;
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < requests; i++) {
            Callable<Boolean> task = () -> {
                start.await();
                try {
                    bookingService.create(new CreateBookingRequest(2L, 7L, 1));
                    return true;
                } catch (BusinessException e) {
                    return false; // NOT_ENOUGH_SEATS
                }
            };
            results.add(pool.submit(task));
        }
        start.countDown();
        int success = 0;
        for (Future<Boolean> f : results) {
            if (f.get(30, TimeUnit.SECONDS)) {
                success++;
            }
        }
        pool.shutdown();

        assertThat(success).isEqualTo(before);
        assertThat(seats(7)).isZero();
    }

    @Test
    void huyVe_traLaiGhe_vaKhongHuyDuocLanHai() {
        int before = seats(2);
        BookingResponse booked = bookingService.create(new CreateBookingRequest(2L, 2L, 3));
        assertThat(seats(2)).isEqualTo(before - 3);

        BookingResponse cancelled = bookingService.cancel(booked.id());
        assertThat(cancelled.status()).isEqualTo("CANCELLED");
        assertThat(seats(2)).isEqualTo(before);

        assertThatThrownBy(() -> bookingService.cancel(booked.id()))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("INVALID_STATE");
    }
}
