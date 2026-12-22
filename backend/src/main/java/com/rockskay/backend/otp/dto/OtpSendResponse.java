package com.rockskay.backend.otp.dto;

import com.rockskay.backend.otp.constants.OtpChannel;
import com.rockskay.backend.otp.constants.OtpPurpose;

public record OtpSendResponse(
        OtpPurpose purpose,
        OtpChannel channel,
        int expiresIn
) {
}