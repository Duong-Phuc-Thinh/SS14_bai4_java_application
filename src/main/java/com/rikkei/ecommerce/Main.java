package com.rikkei.ecommerce;

import com.rikkei.ecommerce.service.CartReservationService;

public class Main {
    public static void main(String[] args) {
        CartReservationService service = new CartReservationService();
        System.out.println(service.reserve(1L, 1));
        System.out.println("So don het han da xu ly: " + service.releaseExpiredReservations());
    }
}
