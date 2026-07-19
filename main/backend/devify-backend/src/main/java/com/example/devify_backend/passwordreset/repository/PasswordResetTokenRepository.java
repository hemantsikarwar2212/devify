package  com.example.devify_backend.passwordreset.respository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.devify_backend.passwordreset.entity.PasswordResetToken;
import java.util.Optional;
import com.example.devify_backend.user.entity.User;
import java.util.List;
import java.util.UUID;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {
    Optional<PasswordResetToken> findByToken(String token);

      List<PasswordResetToken> findAllByUser(User user);
}