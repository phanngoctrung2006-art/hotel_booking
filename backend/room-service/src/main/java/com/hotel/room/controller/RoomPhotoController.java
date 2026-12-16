package com.hotel.room.controller;

import com.hotel.room.dto.PhotoResponse;
import com.hotel.room.dto.*;
import com.hotel.room.service.RoomPhotoService;
import com.hotel.common.Identity.Actor;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class RoomPhotoController {
    private final RoomPhotoService roomPhotoService;

    public RoomPhotoController(RoomPhotoService roomPhotoService) {
        this.roomPhotoService = roomPhotoService;
    }

    @PostMapping("/api/rooms/admin/hotels/{hotelId}/photos")
    public PhotoResponse uploadPhoto(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @RequestParam(required=false) Long roomId,
            @RequestParam MultipartFile file) {
        return roomPhotoService.uploadPhoto(actor, hotelId, roomId, file);
    }

    @DeleteMapping("/api/rooms/admin/hotels/{hotelId}/photos/{id}")
    public void deletePhoto(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @PathVariable String id) {
        roomPhotoService.deletePhoto(actor, hotelId, id);
    }

    @GetMapping("/api/rooms/photos/{id}")
    public ResponseEntity<byte[]> photo(@PathVariable String id) {
        var image = roomPhotoService.photo(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.mime()))
            .header("Cache-Control","public, max-age=300").header("X-Content-Type-Options","nosniff").body(image.content());
    }
}
