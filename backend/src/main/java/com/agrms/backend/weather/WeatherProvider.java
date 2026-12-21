package com.agrms.backend.weather;

import java.math.BigDecimal;

public interface WeatherProvider {
    String providerName();
    WeatherProviderData fetchWeather(BigDecimal latitude, BigDecimal longitude);
}
