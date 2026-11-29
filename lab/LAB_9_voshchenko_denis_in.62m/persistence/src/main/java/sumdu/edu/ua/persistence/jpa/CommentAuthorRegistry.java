package sumdu.edu.ua.persistence.jpa;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CommentAuthorRegistry {
    private final UserRepository users;
    private final TransactionTemplate transaction;

    CommentAuthorRegistry(UserRepository users, PlatformTransactionManager manager) {
        this.users = users;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    UserEntity resolve(String name) {
        try {
            return transaction.execute(status -> users.findByUsername(name)
                    .orElseGet(() -> users.saveAndFlush(new UserEntity(name))));
        } catch (DataIntegrityViolationException ex) {
            return transaction.execute(status -> users.findByUsername(name).orElseThrow(() -> ex));
        }
    }
}
