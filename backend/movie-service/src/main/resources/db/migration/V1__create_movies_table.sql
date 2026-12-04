CREATE TABLE movies (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    title            VARCHAR(150) NOT NULL,
    genre            VARCHAR(60)  NOT NULL,
    release_date     DATE         NOT NULL,
    duration_minutes INT          NOT NULL,
    poster_file      VARCHAR(200) NULL,
    CONSTRAINT pk_movies PRIMARY KEY (id)
);
