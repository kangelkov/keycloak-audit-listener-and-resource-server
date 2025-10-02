CREATE TABLE IF NOT EXISTS pincodes (
                                        id IDENTITY PRIMARY KEY,
                                        pincode VARCHAR(32) NOT NULL UNIQUE CHECK (pincode ~ '^[0-9]{4,10}$')
    );
