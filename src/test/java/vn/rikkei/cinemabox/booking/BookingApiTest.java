package vn.rikkei.cinemabox.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Kiểm tra mã lỗi HTTP và định dạng lỗi chung của API đặt vé. */
@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions postBooking(String json) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void soLuongKhongHopLe_tra400() throws Exception {
        postBooking("{\"customerId\":2,\"showtimeId\":3,\"quantity\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("quantity"));
    }

    @Test
    void suatChieuKhongTonTai_tra404() throws Exception {
        postBooking("{\"customerId\":2,\"showtimeId\":99999,\"quantity\":1}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void thanhToanLoi_tra402() throws Exception {
        // 250.000 x 5 = 1.250.000 > hạn mức
        postBooking("{\"customerId\":2,\"showtimeId\":14,\"quantity\":5}")
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));
    }
}
