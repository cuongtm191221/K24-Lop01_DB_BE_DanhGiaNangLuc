package vn.rikkei.cinemabox.showtime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    /**
     * [Junior] Trừ ghế nguyên tử: kiểm tra và trừ trong CÙNG một câu UPDATE.
     * CSDL khoá dòng khi cập nhật; request đến sau phải chờ và đọc lại giá trị mới,
     * nên không thể có hai request cùng "thấy" còn ghế rồi cùng trừ.
     *
     * @return 1 nếu trừ được, 0 nếu không đủ ghế
     */
    @Modifying(flushAutomatically = true)
    @Query("update Showtime s set s.availableSeats = s.availableSeats - :qty "
            + "where s.id = :id and s.availableSeats >= :qty")
    int decreaseSeats(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("update Showtime s set s.availableSeats = s.availableSeats + :qty where s.id = :id")
    int increaseSeats(@Param("id") Long id, @Param("qty") int qty);
}
