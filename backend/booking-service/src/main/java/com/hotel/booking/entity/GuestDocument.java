package com.hotel.booking.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.hotel.booking.enums.DocumentType;

@Entity
@Table(name = "documents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuestDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private long userId;
    private Long bookingId;
    @Enumerated(EnumType.STRING)
    private DocumentType docType;
    private String mime;
    @Lob
    private byte[] content;

    public GuestDocument(long userId, DocumentType docType, String mime, byte[] content) {
        this.userId = userId;
        this.docType = docType;
        this.mime = mime;
        this.content = content;
    }
}
