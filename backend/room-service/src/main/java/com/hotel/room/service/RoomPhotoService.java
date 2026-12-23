package com.hotel.room.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.room.dto.PhotoResponse;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import com.hotel.common.ImageUpload;
import java.time.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.room.dto.*;
import com.hotel.room.repository.HotelPhotoRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import com.hotel.common.StoredImage;
import org.springframework.web.multipart.MultipartFile;
import com.hotel.room.security.RoomAccessPolicy;
import com.hotel.room.entity.HotelPhoto;

@Service
@Slf4j
public class RoomPhotoService {
    private final RoomAccessPolicy roomAccessPolicy;
    private final HotelPhotoRepository photos;

    public RoomPhotoService(RoomAccessPolicy roomAccessPolicy, HotelPhotoRepository photos) {
        this.roomAccessPolicy = roomAccessPolicy;
        this.photos = photos;
    }

    @Transactional
    public PhotoResponse uploadPhoto(Actor actor, long hotelId, Long roomId, MultipartFile file) {
        roomAccessPolicy.manage(actor,hotelId);
        var image=ImageUpload.read(file);
        roomAccessPolicy.lockHotel(hotelId);
        if(roomId!=null) roomAccessPolicy.ownedRoom(hotelId,roomId);
        if(photos.findPhotoIds(hotelId,roomId).size()>=12) throw new ApiError(409, ErrorMessage.PHOTO_LIMIT);
        String id=UUID.randomUUID().toString();
        photos.save(new HotelPhoto(id, hotelId, roomId, image.mime(), image.bytes(), null));
        CommitLog.afterCommit(() -> log.info("Room photo uploaded actorId={} hotelId={} roomId={}", actor.id(), hotelId, roomId));
        return new PhotoResponse(id, "/api/rooms/photos/" + id);
    }

    public void deletePhoto(Actor actor, long hotelId, String id) {
        roomAccessPolicy.manage(actor,hotelId);
        if(photos.deletePhoto(hotelId, id)==0) throw ApiError.missing();
        log.info("Room photo deleted actorId={} hotelId={}", actor.id(), hotelId);
    }

    public StoredImage photo(String id) {
        var results=photos.findPhoto(id);
        if(results.isEmpty()) throw ApiError.missing();
        return results.get(0);
    }
}
