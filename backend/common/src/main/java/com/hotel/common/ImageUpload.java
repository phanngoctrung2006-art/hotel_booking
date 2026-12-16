package com.hotel.common;

import com.hotel.common.enums.ErrorMessage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

public record ImageUpload(byte[] bytes,String mime) {
    public static ImageUpload read(MultipartFile file) {
        if(file.isEmpty() || file.getSize()>5*1024*1024) throw ApiError.invalid(ErrorMessage.INVALID_IMAGE_SIZE);
        try {
            byte[] data=file.getBytes();
            String mime;
            if(data.length>8 && (data[0]&255)==255 && (data[1]&255)==216 && (data[2]&255)==255) mime="image/jpeg";
            else if(data.length>8 && HexFormat.of().formatHex(data,0,8).equals("89504e470d0a1a0a")) mime="image/png";
            else throw ApiError.invalid(ErrorMessage.UNSUPPORTED_IMAGE_FORMAT);
            try(var stream=ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                var readers=ImageIO.getImageReaders(stream);
                if(!readers.hasNext()) throw ApiError.invalid(ErrorMessage.UNREADABLE_IMAGE);
                var reader=readers.next();
                try {
                    reader.setInput(stream);
                    if((long)reader.getWidth(0)*reader.getHeight(0)>25_000_000 || reader.read(0)==null)
                        throw ApiError.invalid(ErrorMessage.INVALID_IMAGE_CONTENT);
                } finally { reader.dispose(); }
            }
            return new ImageUpload(data,mime);
        } catch(IOException e) { throw ApiError.invalid(ErrorMessage.UNREADABLE_IMAGE); }
    }
}
