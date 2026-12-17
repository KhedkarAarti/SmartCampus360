CREATE TABLE buildings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(120) NOT NULL,
    total_floors INT NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_buildings PRIMARY KEY (id),
    CONSTRAINT uk_buildings_code UNIQUE (code),
    CONSTRAINT uk_buildings_name UNIQUE (name),
    CONSTRAINT chk_buildings_floors CHECK (total_floors > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE classrooms (
    id BIGINT NOT NULL AUTO_INCREMENT,
    building_id BIGINT NOT NULL,
    room_number VARCHAR(30) NOT NULL,
    room_name VARCHAR(100) NULL,
    floor_number INT NOT NULL DEFAULT 0,
    capacity INT NOT NULL,
    room_type VARCHAR(30) NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_classrooms PRIMARY KEY (id),
    CONSTRAINT uk_classrooms_building_room UNIQUE (building_id, room_number),
    CONSTRAINT chk_classrooms_capacity CHECK (capacity > 0),
    CONSTRAINT fk_classrooms_building FOREIGN KEY (building_id) REFERENCES buildings (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_classrooms_type_available ON classrooms (room_type, available);
