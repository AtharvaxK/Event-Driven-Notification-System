package com.atharva.notification_system.Service;

import com.atharva.notification_system.Exceptions.SendMailException;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender javaMailSender;

    public void sendEmail(String to,String subject,String body){

        SimpleMailMessage simpleMailMessage=new SimpleMailMessage();
        simpleMailMessage.setTo(to);
        simpleMailMessage.setSubject(subject);
        simpleMailMessage.setText(body);

        try {
            javaMailSender.send(simpleMailMessage);
        }
        catch (MailSendException e){
            throw new SendMailException("Error in sending mail");
        }

    }
}
