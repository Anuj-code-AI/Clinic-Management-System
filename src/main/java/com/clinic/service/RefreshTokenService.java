package com.clinic.service;

import com.clinic.model.entity.RefreshToken;
import com.clinic.model.entity.User;

public interface RefreshTokenService {

 String issue(User user, String ipAddress);

 String rotate(String rawToken, String ipAddress);

 RefreshToken validate(String rawToken);

 void revoke(RefreshToken token, String ipAddress);
}
