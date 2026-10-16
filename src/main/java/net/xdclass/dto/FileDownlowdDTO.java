package net.xdclass.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileDownlowdDTO {
    private String fileName;

    private String downloadUrl;
}
