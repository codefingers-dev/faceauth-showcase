package com.codefingers.FaceAuth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor; /**
 * Delete Account Request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteAccountRequest {

    @NotBlank(message = "Password is required for account deletion")
    private String password;

    @NotBlank(message = "Please confirm deletion")
    @Pattern(regexp = "DELETE", message = "Type DELETE to confirm")
    private String confirmation;
}
