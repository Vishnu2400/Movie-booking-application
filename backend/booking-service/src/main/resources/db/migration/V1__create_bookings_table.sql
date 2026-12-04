CREATE TABLE bookings (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    username        VARCHAR(50)    NOT NULL,
    customer_name   VARCHAR(100)   NOT NULL,
    movie_id        BIGINT         NOT NULL,
    movie_title     VARCHAR(150)   NOT NULL,
    booked_at       TIMESTAMP      NOT NULL,
    premium_tickets INT            NOT NULL,
    normal_tickets  INT            NOT NULL,
    premium_price   DECIMAL(10, 2) NOT NULL,
    normal_price    DECIMAL(10, 2) NOT NULL,
    total           DECIMAL(10, 2) NOT NULL,
    CONSTRAINT pk_bookings PRIMARY KEY (id)
);

CREATE INDEX idx_bookings_username ON bookings (username, booked_at);
CREATE INDEX idx_bookings_movie ON bookings (movie_id);
