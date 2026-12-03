package com.moneymanager.service;

import static com.moneymanager.dto.Models.*;

import com.moneymanager.entity.Account;
import com.moneymanager.repository.Accounts;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Identity {
    private final Accounts accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final MailDelivery mail;
    private final String frontend;
    private final String issuer;
    private final String dummyHash;
    private final SecureRandom random = new SecureRandom();

    public Identity(Accounts accounts, PasswordEncoder passwords, JwtEncoder jwt, MailDelivery mail,
                    @Value("${app.frontend-url}") String frontend,
                    @Value("${app.backend-url}") String issuer) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwt = jwt;
        this.mail = mail;
        this.frontend = frontend;
        this.issuer = issuer;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Registration register(Register input) {
        validatePassword(input.password());
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        Account account = accounts.findForUpdateByEmail(email).orElseGet(Account::new);
        if (account.active) throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already registered.");
        if (account.id != null && !passwords.matches(input.password(), account.passwordHash)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending registration already uses this email.");
        }
        if (account.activationExpiry != null &&
                account.activationExpiry.isAfter(Instant.now().plus(Duration.ofHours(24).minusMinutes(1)))) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Wait a minute before requesting another link.");
        }
        account.name = input.name().strip();
        account.email = email;
        account.passwordHash = passwords.encode(input.password());
        byte[] tokenBytes = new byte[32];
        random.nextBytes(tokenBytes);
        String token = HexFormat.of().formatHex(tokenBytes);
        account.activationHash = hash(token);
        account.activationExpiry = Instant.now().plus(Duration.ofHours(24));
        accounts.saveAndFlush(account);
        String link = frontend + "/activate#token=" + token;
        mail.send(email, "Activate your Money Manager account", "Activate your account within 24 hours:\n" + link, null);
        return new Registration("Your activation link is ready.", mail.isLocal() ? link : null);
    }

    @Transactional
    public void activate(Activate input) {
        validatePassword(input.password());
        Account account = accounts.findByActivationHash(hash(input.token()))
            .filter(found -> found.activationExpiry.isAfter(Instant.now()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "This activation link is invalid or expired."));
        if (!passwords.matches(input.password(), account.passwordHash)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the password you used to register.");
        }
        account.active = true;
        account.activationHash = null;
        account.activationExpiry = null;
    }

    @Transactional(readOnly = true)
    public Session login(Login input) {
        validatePassword(input.password());
        Account account = accounts.findByEmail(input.email().strip().toLowerCase(Locale.ROOT)).orElse(null);
        boolean matches = passwords.matches(input.password(), account == null ? dummyHash : account.passwordHash);
        if (account == null || !matches) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        if (!account.active) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Activate your account before signing in.");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(account.id.toString())
            .issuedAt(now).expiresAt(now.plus(Duration.ofHours(2))).build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Session(token, view(account));
    }

    @Transactional(readOnly = true)
    public Profile profile(long id) { return view(find(id)); }

    @Transactional
    public Profile update(long id, ProfileUpdate update) {
        Account account = find(id);
        account.name = update.name().strip();
        return view(account);
    }

    @Transactional
    public Profile upload(long id, MultipartFile file) {
        Account account = find(id);
        try (InputStream input = file.getInputStream(); var imageInput = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                reader.setInput(imageInput);
                String type = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!Set.of("png", "jpeg").contains(type) || reader.getWidth(0) > 2048 || reader.getHeight(0) > 2048) {
                    throw invalidImage();
                }
                BufferedImage image = reader.read(0);
                int size = Math.min(image.getWidth(), image.getHeight());
                BufferedImage avatar = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
                var graphics = avatar.createGraphics();
                try {
                    int x = (image.getWidth() - size) / 2;
                    int y = (image.getHeight() - size) / 2;
                    graphics.drawImage(image, 0, 0, 256, 256, x, y, x + size, y + size, null);
                } finally {
                    graphics.dispose();
                }
                var output = new ByteArrayOutputStream();
                ImageIO.write(avatar, "jpeg", output);
                account.avatar = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
                return view(account);
            } finally {
                reader.dispose();
            }
        } catch (IOException failure) {
            throw invalidImage();
        }
    }

    private ResponseStatusException invalidImage() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PNG or JPEG under 1 MB and up to 2048 × 2048.");
    }

    private Account find(long id) {
        return accounts.findById(id).filter(account -> account.active)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again."));
    }

    private Profile view(Account account) {
        return new Profile(account.id, account.name, account.email, account.avatar);
    }

    private static void validatePassword(String value) {
        if (value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must fit within 72 UTF-8 bytes.");
        }
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
