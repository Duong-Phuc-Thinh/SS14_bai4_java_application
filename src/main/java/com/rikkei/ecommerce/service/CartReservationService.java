package com.rikkei.ecommerce.service;

import com.rikkei.ecommerce.entity.Order;
import com.rikkei.ecommerce.entity.Product;
import com.rikkei.ecommerce.util.HibernateUtils;
import jakarta.persistence.LockModeType;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.time.LocalDateTime;
import java.util.List;

public class CartReservationService {
    public String reserve(Long productId, int quantity) {
        Transaction tx = null;

        try (Session session = HibernateUtils.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            Product product = session.find(Product.class, productId, LockModeType.PESSIMISTIC_WRITE);
            if (product == null || product.isDeleted()) {
                throw new IllegalArgumentException("San pham khong kha dung!");
            }
            if (product.getStock() < quantity) {
                rollbackQuietly(tx);
                return "Khong du hang de giu";
            }

            product.setStock(product.getStock() - quantity);
            Order order = new Order(productId, quantity, "PENDING", LocalDateTime.now().plusMinutes(15));
            session.persist(order);

            tx.commit();
            return "Da giu hang trong 15 phut";
        } catch (Exception e) {
            rollbackQuietly(tx);
            return "Giu hang that bai: " + e.getMessage();
        }
    }

    public String pay(Long orderId) {
        Transaction tx = null;

        try (Session session = HibernateUtils.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            Order order = session.get(Order.class, orderId);
            if (order == null || !"PENDING".equals(order.getStatus())) {
                throw new IllegalStateException("Don hang khong hop le de thanh toan!");
            }
            if (order.getReservedUntil().isBefore(LocalDateTime.now())) {
                throw new IllegalStateException("Don hang da het thoi gian giu!");
            }

            order.setStatus("PAID");
            tx.commit();
            return "Thanh toan thanh cong";
        } catch (Exception e) {
            rollbackQuietly(tx);
            return "Thanh toan that bai: " + e.getMessage();
        }
    }

    public int releaseExpiredReservations() {
        Transaction tx = null;

        try (Session session = HibernateUtils.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            List<Order> expiredOrders = session.createQuery("""
                    from Order o
                    where o.status = :status and o.reservedUntil < :now
                    """, Order.class)
                    .setParameter("status", "PENDING")
                    .setParameter("now", LocalDateTime.now())
                    .list();

            for (Order order : expiredOrders) {
                Product product = session.find(Product.class, order.getProductId(), LockModeType.PESSIMISTIC_WRITE);
                if (product != null && !product.isDeleted()) {
                    product.setStock(product.getStock() + order.getQuantity());
                }
                order.setStatus("EXPIRED");
            }

            tx.commit();
            return expiredOrders.size();
        } catch (Exception e) {
            rollbackQuietly(tx);
            System.out.println("Hoan kho that bai: " + e.getMessage());
            return 0;
        }
    }

    private void rollbackQuietly(Transaction tx) {
        try {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
        } catch (Exception ignored) {
        }
    }
}
