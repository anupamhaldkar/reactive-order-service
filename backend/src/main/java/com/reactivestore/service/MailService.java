package com.reactivestore.service;

import com.reactivestore.model.OrderItem;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    public Mono<Void> sendEmail(String to, String subject, String htmlBody) {
        if (!mailEnabled) {
            log.info("Email sending disabled. Skipped email to: {}, Subject: {}", to, subject);
            return Mono.empty();
        }

        return Mono.fromRunnable(() -> {
            try {
                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                
                helper.setFrom("noreply@reactivestore.com");
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlBody, true);
                
                mailSender.send(mimeMessage);
                log.info("HTML Email sent to: {}", to);
            } catch (MessagingException e) {
                log.error("Failed to send HTML email to: {}", to, e);
            }
        })
        .subscribeOn(Schedulers.boundedElastic())
        .then();
    }

    public Mono<Void> sendOrderConfirmation(String to, Long orderId, Double amount, List<OrderItem> items) {
        String subject = "Order Confirmation - #" + orderId;
        
        StringBuilder itemRows = new StringBuilder();
        for (OrderItem item : items) {
            itemRows.append("<tr>")
                .append("<td style='padding:10px; border-bottom:1px solid #eee;'>Product ID: ").append(item.getProductId()).append("</td>")
                .append("<td style='padding:10px; border-bottom:1px solid #eee; text-align:center;'>").append(item.getQuantity()).append("</td>")
                .append("<td style='padding:10px; border-bottom:1px solid #eee; text-align:right;'>$").append(String.format("%.2f", item.getSubtotal())).append("</td>")
                .append("</tr>");
        }

        String htmlBody = """
            <!DOCTYPE html>
            <html>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; color: #333; line-height: 1.6; max-width: 600px; margin: 0 auto; padding: 20px; border: 1px solid #eee; border-radius: 10px;">
                <div style="text-align: center; margin-bottom: 30px;">
                    <h1 style="color: #3b82f6; margin-bottom: 10px;">Reactive Store</h1>
                    <p style="color: #777; font-size: 14px;">Order Confirmation</p>
                </div>
                <p>Hello,</p>
                <p>Your order <strong>#%d</strong> has been successfully placed. Here is your summary:</p>
                
                <table style="width: 100%%; border-collapse: collapse; margin: 20px 0;">
                    <thead>
                        <tr style="background: #f8f9fa;">
                            <th style="padding: 10px; text-align: left; border-bottom: 2px solid #3b82f6;">Item</th>
                            <th style="padding: 10px; text-align: center; border-bottom: 2px solid #3b82f6;">Qty</th>
                            <th style="padding: 10px; text-align: right; border-bottom: 2px solid #3b82f6;">Price</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>
                
                <div style="text-align: right; margin-top: 20px;">
                    <h2 style="color: #3b82f6;">Total: $%.2f</h2>
                </div>
                
                <div style="margin-top: 40px; padding-top: 20px; border-top: 1px solid #eee; font-size: 12px; color: #aaa; text-align: center;">
                    <p>If you have any questions, please contact our support.</p>
                    <p>&copy; 2026 Reactive Store. All rights reserved.</p>
                </div>
            </body>
            </html>
            """.formatted(orderId, itemRows.toString(), amount);
        
        return sendEmail(to, subject, htmlBody);
    }

    public Mono<Void> sendStatusUpdate(String to, Long orderId, String oldStatus, String newStatus) {
        String subject = "Order Status Update - #" + orderId;
        String htmlBody = """
            <!DOCTYPE html>
            <html>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; color: #333; line-height: 1.6; max-width: 600px; margin: 0 auto; padding: 20px; border: 1px solid #eee; border-radius: 10px;">
                <div style="text-align: center; margin-bottom: 30px;">
                    <h1 style="color: #3b82f6; margin-bottom: 10px;">Order Update</h1>
                </div>
                <p>Hello,</p>
                <p>The status of your order <strong>#%d</strong> has been updated:</p>
                
                <div style="background: #f8f9fa; padding: 20px; border-radius: 10px; text-align: center; margin: 30px 0;">
                    <span style="color: #999; text-decoration: line-through; font-size: 18px;">%s</span>
                    <span style="margin: 0 20px; font-size: 24px;">&rarr;</span>
                    <span style="color: #10b981; font-weight: bold; font-size: 22px; border-bottom: 2px solid #10b981;">%s</span>
                </div>
                
                <p>You can track the progress of your delivery by logging into your dashboard.</p>
                
                <div style="margin-top: 40px; padding-top: 20px; border-top: 1px solid #eee; font-size: 12px; color: #aaa; text-align: center;">
                    <p>&copy; 2026 Reactive Store. All rights reserved.</p>
                </div>
            </body>
            </html>
            """.formatted(orderId, oldStatus, newStatus);
        return sendEmail(to, subject, htmlBody);
    }

    public Mono<Void> sendPasswordResetEmail(String to, String token) {
        String subject = "Password Reset Request";
        String resetUrl = "http://localhost:5173/reset-password?token=" + token;
        
        String htmlBody = """
            <!DOCTYPE html>
            <html>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; color: #333; line-height: 1.6; max-width: 600px; margin: 0 auto; padding: 20px; border: 1px solid #eee; border-radius: 10px;">
                <div style="text-align: center; margin-bottom: 30px;">
                    <h1 style="color: #3b82f6; margin-bottom: 10px;">Password Reset</h1>
                </div>
                <p>Hello,</p>
                <p>We received a request to reset your password. If you didn't make this request, you can safely ignore this email.</p>
                <p>Otherwise, click the button below to set a new password. This link will expire in 1 hour.</p>
                
                <div style="text-align: center; margin: 40px 0;">
                    <a href="%s" style="background-color: #3b82f6; color: white; padding: 12px 30px; text-decoration: none; border-radius: 5px; font-weight: bold; display: inline-block;">Reset Password</a>
                </div>
                
                <p>If the button doesn't work, copy and paste this link into your browser:</p>
                <p style="word-break: break-all; color: #777; font-size: 14px;">%s</p>
                
                <div style="margin-top: 40px; padding-top: 20px; border-top: 1px solid #eee; font-size: 12px; color: #aaa; text-align: center;">
                    <p>&copy; 2026 Reactive Store. All rights reserved.</p>
                </div>
            </body>
            </html>
            """.formatted(resetUrl, resetUrl);
            
        return sendEmail(to, subject, htmlBody);
    }
}
