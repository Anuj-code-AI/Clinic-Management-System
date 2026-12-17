package com.clinic.util;

import com.clinic.booking.controller.PublicBookingController;
import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.service.AppointmentBookingService;
import com.clinic.controller.AuthController;
import com.clinic.dto.request.LoginRequest;
import com.clinic.otp.controller.BookingOtpController;
import com.clinic.otp.dto.request.SendOtpRequest;
import com.clinic.otp.service.OtpService;
import com.clinic.security.RefreshCookieFactory;
import com.clinic.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientIpResolverTest {

    private ClientIpResolver localNgrokResolver() {
        return new ClientIpResolver(true, List.of("127.0.0.1", "::1"));
    }

    @Test
    void returnsNullForNullRequest() {
        ClientIpResolver resolver = localNgrokResolver();
        assertNull(resolver.resolveClientIp(null));
    }

    @Test
    void directLocalhostWithoutForwardingHeadersReturnsRemoteAddr() {
        ClientIpResolver resolver = localNgrokResolver();

        MockHttpServletRequest ipv4Request = new MockHttpServletRequest();
        ipv4Request.setRemoteAddr("127.0.0.1");
        assertEquals("127.0.0.1", resolver.resolveClientIp(ipv4Request));

        MockHttpServletRequest ipv6Request = new MockHttpServletRequest();
        ipv6Request.setRemoteAddr("0:0:0:0:0:0:0:1");
        assertEquals("0:0:0:0:0:0:0:1", resolver.resolveClientIp(ipv6Request));
    }

    @Test
    void trustedNgrokProxyResolvesClientIpv4AndIpv6FromXForwardedFor() {
        ClientIpResolver resolver = localNgrokResolver();

        MockHttpServletRequest ipv4Client = new MockHttpServletRequest();
        ipv4Client.setRemoteAddr("0:0:0:0:0:0:0:1");
        ipv4Client.addHeader("X-Forwarded-For", "203.0.113.45");
        assertEquals("203.0.113.45", resolver.resolveClientIp(ipv4Client));

        MockHttpServletRequest ipv6Client = new MockHttpServletRequest();
        ipv6Client.setRemoteAddr("127.0.0.1");
        ipv6Client.addHeader("X-Forwarded-For", "2001:db8::10");
        assertEquals("2001:db8:0:0:0:0:0:10", resolver.resolveClientIp(ipv6Client));
    }

    @Test
    void multipleForwardedIpsWalkRightToLeftSkippingTrustedProxies() {
        ClientIpResolver resolver = new ClientIpResolver(
                true,
                List.of("127.0.0.1", "::1", "10.0.0.0/8")
        );

        // Forged leftmost IP (9.9.9.9) must be ignored in favor of the rightmost untrusted hop.
        MockHttpServletRequest forgedLeft = new MockHttpServletRequest();
        forgedLeft.setRemoteAddr("127.0.0.1");
        forgedLeft.addHeader("X-Forwarded-For", "9.9.9.9, 203.0.113.50");
        assertEquals("203.0.113.50", resolver.resolveClientIp(forgedLeft));

        // Multi-hop trusted proxy chain skips 10.0.0.5 and resolves 198.51.100.7.
        MockHttpServletRequest multiProxy = new MockHttpServletRequest();
        multiProxy.setRemoteAddr("127.0.0.1");
        multiProxy.addHeader("X-Forwarded-For", "198.51.100.7, 10.0.0.5");
        assertEquals("198.51.100.7", resolver.resolveClientIp(multiProxy));
    }

    @Test
    void malformedForwardedIpFailsClosedToRemoteAddr() {
        ClientIpResolver resolver = localNgrokResolver();

        for (String badHeader : List.of(
                "not-an-ip",
                "999.999.999.999",
                "203.0.113.10, bad-hop",
                "203.0.113.10, "
        )) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRemoteAddr("127.0.0.1");
            request.addHeader("X-Forwarded-For", badHeader);
            assertEquals("127.0.0.1", resolver.resolveClientIp(request), "Header: " + badHeader);
        }
    }

    @Test
    void directUntrustedClientForgingXForwardedForIsIgnored() {
        ClientIpResolver resolver = localNgrokResolver();

        MockHttpServletRequest forgedRequest = new MockHttpServletRequest();
        forgedRequest.setRemoteAddr("198.51.100.20");
        forgedRequest.addHeader("X-Forwarded-For", "127.0.0.1");
        assertEquals("198.51.100.20", resolver.resolveClientIp(forgedRequest));
    }

    @Test
    void disabledProxyTrustIgnoresForwardingHeadersEvenFromLocalhost() {
        ClientIpResolver resolver = new ClientIpResolver(false, List.of("127.0.0.1", "::1"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.77");
        assertEquals("127.0.0.1", resolver.resolveClientIp(request));
    }

    @Test
    void supportsRfc7239ForwardedHeaderFromTrustedProxy() {
        ClientIpResolver resolver = localNgrokResolver();

        MockHttpServletRequest ipv4 = new MockHttpServletRequest();
        ipv4.setRemoteAddr("127.0.0.1");
        ipv4.addHeader("Forwarded", "for=198.51.100.8;proto=https");
        assertEquals("198.51.100.8", resolver.resolveClientIp(ipv4));

        MockHttpServletRequest ipv6 = new MockHttpServletRequest();
        ipv6.setRemoteAddr("127.0.0.1");
        ipv6.addHeader("Forwarded", "for=\"[2001:db8::1]:443\";proto=https");
        assertEquals("2001:db8:0:0:0:0:0:1", resolver.resolveClientIp(ipv6));
    }

    @Test
    void controllersPassResolvedClientIpToOtpAuthAndBookingServices() {
        ClientIpResolver resolver = localNgrokResolver();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("0:0:0:0:0:0:0:1");
        request.addHeader("X-Forwarded-For", "203.0.113.99");

        OtpService otpService = mock(OtpService.class);
        BookingOtpController otpController = new BookingOtpController(otpService, resolver);
        SendOtpRequest sendOtpRequest = mock(SendOtpRequest.class);
        otpController.sendOtp(sendOtpRequest, request);
        verify(otpService).sendBookingOtp(eq(sendOtpRequest), eq("203.0.113.99"));

        AuthService authService = mock(AuthService.class);
        when(authService.login(any(), any(), any())).thenReturn(
                new AuthService.TokenResult("access", "refresh", Instant.now(), "admin", "ADMIN")
        );
        RefreshCookieFactory cookieFactory = mock(RefreshCookieFactory.class);
        when(cookieFactory.create(any())).thenReturn(
                org.springframework.http.ResponseCookie.from("refreshToken", "refresh").build()
        );
        AuthController authController = new AuthController(authService, cookieFactory, resolver);
        authController.login(new LoginRequest("admin", "secret"), request);
        verify(authService).login(eq("admin"), eq("secret"), eq("203.0.113.99"));

        AppointmentBookingService bookingService = mock(AppointmentBookingService.class);
        PublicBookingController bookingController = new PublicBookingController(bookingService, resolver);
        BookingRequest bookingRequest = mock(BookingRequest.class);
        bookingController.bookAppointment(bookingRequest, request);
        verify(bookingService).bookAppointment(eq(bookingRequest), eq("203.0.113.99"));
    }
}
