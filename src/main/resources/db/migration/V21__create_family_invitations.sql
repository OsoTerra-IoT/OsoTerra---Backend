CREATE TABLE family_invitations (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    farmer_id     BIGINT       NOT NULL REFERENCES user_accounts (id),
    invitee_email VARCHAR(120) NOT NULL,
    member_id     BIGINT       REFERENCES user_accounts (id),
    status        VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMP    NOT NULL,
    responded_at  TIMESTAMP,
    CONSTRAINT ck_family_invitations_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED', 'EXPIRED')),
    -- An accepted invitation always records the account that accepted it.
    CONSTRAINT ck_family_invitations_member CHECK (status <> 'ACCEPTED' OR member_id IS NOT NULL)
);

CREATE INDEX ix_family_invitations_farmer ON family_invitations (farmer_id);
CREATE INDEX ix_family_invitations_invitee_email ON family_invitations (invitee_email);

-- Read access checks look up the accepted invitations of a family member.
CREATE INDEX ix_family_invitations_accepted_member
    ON family_invitations (member_id)
    WHERE status = 'ACCEPTED';
