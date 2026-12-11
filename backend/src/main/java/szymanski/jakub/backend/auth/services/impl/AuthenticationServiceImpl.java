package szymanski.jakub.backend.auth.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import szymanski.jakub.backend.auth.dtos.requests.AuthenticationRequest;
import szymanski.jakub.backend.auth.dtos.requests.RegistrationRequest;
import szymanski.jakub.backend.auth.dtos.responses.AuthenticationResponse;
import szymanski.jakub.backend.auth.exceptions.TokenExpiredException;
import szymanski.jakub.backend.auth.exceptions.TokenNotFoundException;
import szymanski.jakub.backend.auth.services.AuthenticationService;
import szymanski.jakub.backend.common.Mapper;
import szymanski.jakub.backend.common.exceptionhandler.ApplicationException;
import szymanski.jakub.backend.email.EmailTemplateName;
import szymanski.jakub.backend.email.exceptions.EmailDeliveryException;
import szymanski.jakub.backend.email.services.EmailService;
import szymanski.jakub.backend.role.entities.RoleEntity;
import szymanski.jakub.backend.role.exceptions.RoleNotFoundException;
import szymanski.jakub.backend.role.repositories.RoleRepository;
import szymanski.jakub.backend.security.JwtService;
import szymanski.jakub.backend.user.dtos.UserDto;
import szymanski.jakub.backend.user.entities.TokenEntity;
import szymanski.jakub.backend.user.entities.UserEntity;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;
import szymanski.jakub.backend.user.repositories.TokenRepository;
import szymanski.jakub.backend.user.repositories.UserRepository;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;

import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final Mapper<UserEntity, UserDto> userMapper;

    @Value("${application.mailing.frontend.activation-url}")
    private String activationUrl;

    @Transactional(noRollbackFor = EmailDeliveryException.class)
    public UserDto register(RegistrationRequest request) {
        RoleEntity userRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new RoleNotFoundException("Role USER was not initialized"));

        UserEntity user = UserEntity.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .email(request.email())
                .locked(false)
                .enabled(false)
                .roles(List.of(userRole))
                .build();

        UserEntity registeredUser = userRepository.save(user);
        sendValidationEmail(user);

        return userMapper.mapTo(registeredUser);
    }

    public void sendValidationEmail(UserEntity user) {
        String newToken = generateAndSaveActivationToken(user);

        emailService.sendEmail(
                user.getEmail(),
                user.getUsername(),
                EmailTemplateName.ACTIVATE_ACCOUNT,
                activationUrl,
                newToken,
                "Account activation"
        );
    }

    public String generateAndSaveActivationToken(UserEntity user) {
        String activationToken = generateActivationCode(6);
        LocalDateTime now = LocalDateTime.now();

        TokenEntity token = TokenEntity.builder()
                .token(activationToken)
                .createdAt(now)
                .expiresAt(now.plusMinutes(10))
                .user(user)
                .build();

        tokenRepository.save(token);
        return activationToken;
    }

    public String generateActivationCode(int length) {
        String characters = "0123456789";
        StringBuilder codeBuilder = new StringBuilder();
        SecureRandom secureRandom = new SecureRandom();
        for(int i = 0; i < length; i++) {
            int randomIndex  = secureRandom.nextInt(characters.length());
            codeBuilder.append(characters.charAt(randomIndex));
        }
        return codeBuilder.toString();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(),
                        request.password()
                )
        );
        var claims = new HashMap<String, Object>();
        var user = ((UserEntity)auth.getPrincipal());
        claims.put("username", user.getUsername());
        String jwtToken = jwtService.generateToken(claims, user);
        return new AuthenticationResponse(jwtToken);
    }

    @Transactional(noRollbackFor = {TokenExpiredException.class, EmailDeliveryException.class})
    public void activateAccount(String token) {
        TokenEntity savedToken = tokenRepository.findByToken(token).orElseThrow(
                () -> new TokenNotFoundException("Invalid token")
        );

        if(LocalDateTime.now().isAfter(savedToken.getExpiresAt())) {
            sendValidationEmail(savedToken.getUser());
            throw new TokenExpiredException("Activation token has expired. A new token has been sent.");
        }

        UserEntity user = userRepository.findById(savedToken.getUser().getId())
                .orElseThrow(
                        () -> new UserNotFoundException(USER_NOT_FOUND.getDescription())
                );

        user.setEnabled(true);
        userRepository.save(user);

        savedToken.setValidatedAt(LocalDateTime.now());
        tokenRepository.save(savedToken);
    }
}
