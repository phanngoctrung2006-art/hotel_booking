package com.hotel.booking.controller;

import com.hotel.booking.dto.DocumentResponse;
import com.hotel.booking.dto.*;
import com.hotel.booking.service.GuestDocumentService;
import com.hotel.common.Identity.Actor;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/bookings")
public class GuestDocumentController {
    private final GuestDocumentService guestDocumentService;

    public GuestDocumentController(GuestDocumentService guestDocumentService) {
        this.guestDocumentService = guestDocumentService;
    }

    @PostMapping("/documents")
    public DocumentResponse upload(@AuthenticationPrincipal Actor actor,
            @RequestParam String type,
            @RequestParam MultipartFile file) {
        return guestDocumentService.upload(actor, type, file);
    }

    @GetMapping("/documents/{documentId}")
    public ResponseEntity<byte[]> document(@AuthenticationPrincipal Actor actor,
            @PathVariable String documentId) {
        var image = guestDocumentService.document(actor, documentId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff")
            .contentType(MediaType.parseMediaType(image.mime())).body(image.content());
    }
}
