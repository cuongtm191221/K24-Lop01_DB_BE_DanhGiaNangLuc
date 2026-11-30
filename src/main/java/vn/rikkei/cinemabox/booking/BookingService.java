package vn.rikkei.cinemabox.booking;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.BusinessException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
public class BookingService {

    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";

    private final BookingRepository bookingRepository;
    private final ShowtimeRepository showtimeRepository;
    private final CustomerRepository customerRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(BookingRepository bookingRepository, ShowtimeRepository showtimeRepository,
                          CustomerRepository customerRepository, PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.showtimeRepository = showtimeRepository;
        this.customerRepository = customerRepository;
        this.paymentGateway = paymentGateway;
    }

    /**
     * Đặt vé trong MỘT transaction:
     * 1) kiểm tra khách, suất chiếu tồn tại (404)
     * 2) trừ ghế nguyên tử; không đủ ghế -> 409 NOT_ENOUGH_SEATS
     * 3) tính tiền (GOLD giảm 15%, làm tròn xuống), lưu booking
     * 4) gọi thanh toán; nếu PaymentFailedException (RuntimeException) bay ra khỏi phương thức,
     *    Spring rollback toàn bộ: ghế đã trừ và booking đã lưu đều được hoàn tác.
     */
    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        Customer customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + req.customerId()));
        Showtime showtime = showtimeRepository.findById(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + req.showtimeId()));

        int updated = showtimeRepository.decreaseSeats(showtime.getId(), req.quantity());
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "NOT_ENOUGH_SEATS",
                    "Suất chiếu id=" + showtime.getId() + " không đủ " + req.quantity() + " ghế");
        }

        long amount = showtime.getPrice() * req.quantity();
        if ("GOLD".equals(customer.getMemberLevel())) {
            amount = amount * 85 / 100;
        }

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(req.quantity());
        booking.setTotalAmount(amount);
        booking.setStatus(CONFIRMED);
        bookingRepository.save(booking);

        String paymentRef = paymentGateway.charge(customer.getId(), amount);
        booking.setPaymentRef(paymentRef);
        return BookingResponse.from(booking);
    }

    /** Huỷ vé đã xác nhận và trả ghế. Vé không ở trạng thái CONFIRMED -> 409 INVALID_STATE. */
    @Transactional
    public BookingResponse cancel(Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + bookingId));
        if (!CONFIRMED.equals(booking.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_STATE",
                    "Vé id=" + bookingId + " đang ở trạng thái " + booking.getStatus() + ", không huỷ được");
        }
        booking.setStatus(CANCELLED);
        showtimeRepository.increaseSeats(booking.getShowtime().getId(), booking.getQuantity());
        return BookingResponse.from(booking);
    }
}
