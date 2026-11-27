package com.backhaulconnect.booking.domain.validation;
public interface QuoteSigner {String sign(QuoteClaims quote);QuoteClaims verify(String token);}
