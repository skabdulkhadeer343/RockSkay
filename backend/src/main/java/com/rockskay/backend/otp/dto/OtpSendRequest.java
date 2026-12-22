package com.rockskay.backend.otp.dto;

import com.rockskay.backend.otp.constants.OtpChannel;
import com.rockskay.backend.otp.constants.OtpPurpose;


public record OtpSendRequest(
        String userId,
        String destination,
        OtpPurpose purpose,
        OtpChannel channel
) {
}