package com.clinic.security;

import com.clinic.model.entity.User;
import com.clinic.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ClinicUserDetailsService implements UserDetailsService {

 private final UserRepository users;

 @Override
 public UserDetails loadUserByUsername(String login) {

  User user = users.findByUsernameIgnoreCase(login)
          .or(() -> users.findByEmailIgnoreCase(login))
          .orElseThrow(() ->
                  new UsernameNotFoundException("Invalid credentials")
          );

  return new CustomUserDetails(
          user.getId(),
          user.getUsername(),
          user.getEmail(),
          user.getPasswordHash(),
          user.getRole(),
          user.isActive()
  );
 }
}
