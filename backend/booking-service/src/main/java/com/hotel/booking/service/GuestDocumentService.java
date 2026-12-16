package com.hotel.booking.service;

import com.hotel.booking.dto.DocumentResponse;
import com.hotel.booking.entity.GuestDocument;
import com.hotel.booking.enums.DocumentType;
import com.hotel.booking.repository.GuestDocumentRepository;
import com.hotel.common.ApiError;
import com.hotel.common.Identity.Actor;
import com.hotel.common.ImageUpload;
import com.hotel.common.StoredImage;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GuestDocumentService {
    private final GuestDocumentRepository guestDocumentRepository;

    public DocumentResponse upload(Actor actor, String type, MultipartFile file) {
        actor.require(UserRole.CUSTOMER);
        DocumentType docType;
        try {
            docType = DocumentType.valueOf(type);
        } catch (IllegalArgumentException | NullPointerException invalid) {
            throw ApiError.invalid(ErrorMessage.INVALID_DOCUMENT_TYPE);
        }
        var image = ImageUpload.read(file);
        var document = new GuestDocument(actor.id(), docType, image.mime(), image.bytes());
        return new DocumentResponse(guestDocumentRepository.save(document).getId());
    }

    public StoredImage document(Actor actor, String documentId) {
        return guestDocumentRepository.findAccessibleDocument(
            documentId, actor.id(), actor.role() == UserRole.STAFF, actor.hotelId()
        ).orElseThrow(ApiError::missing);
    }

    public void removeExpiredDocuments() {
        guestDocumentRepository.deleteExpiredDocuments();
    }
}
