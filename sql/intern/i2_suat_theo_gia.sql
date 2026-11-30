-- I2. Suất chiếu giá từ 90.000 đến 110.000 (tính cả hai mức), còn ghế.
SELECT m.title, r.name AS room_name, s.start_time, s.price
FROM showtimes s
JOIN movies m ON m.id = s.movie_id
JOIN rooms r ON r.id = s.room_id
WHERE s.price BETWEEN 90000 AND 110000
  AND s.available_seats > 0
ORDER BY s.price DESC, s.start_time ASC;
