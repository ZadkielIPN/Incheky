package org.handel.incheki.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginNfcRequest {

    @NotBlank(message = "El UID NFC no puede estar vacío")
    @Size(max = 255, message = "El UID NFC no puede superar 255 caracteres")
    private String uidNfc;
}
