package br.api.universum.identity.user;

import br.api.universum.identity.shared.exception.EmailAlreadyInUseException;
import br.api.universum.identity.shared.exception.InvalidSortException;
import br.api.universum.identity.shared.exception.UserNotFoundException;
import br.api.universum.identity.support.UserFixtures;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID NON_EXISTENT_ID = UUID.randomUUID();

    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwordEncoder;

    private static User existingUser() {
        return UserFixtures.user(USER_ID);
    }

    private UserService service() {
        return new UserService(users, passwordEncoder);
    }

    private void saveReturnsArgument() {
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Nested
    class Register {

        @Test
        void shouldEncodePasswordAndPersistUserWithDefaultRole() {
            when(users.existsByEmail("john@universum.api.br")).thenReturn(false);
            when(passwordEncoder.encode("secret")).thenReturn("encoded");
            saveReturnsArgument();

            UserResponse response = service()
                    .register(new RegisterUserRequest("john@universum.api.br", "secret", "John"));

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(users).save(captor.capture());
            assertThat(captor.getValue().getPassword()).isEqualTo("encoded");
            assertThat(response.email()).isEqualTo("john@universum.api.br");
            assertThat(response.name()).isEqualTo("John");
            assertThat(response.roles()).isEqualTo(User.DEFAULT_ROLE);
        }

        @Test
        void shouldFailWhenEmailAlreadyInUse() {
            when(users.existsByEmail("john@universum.api.br")).thenReturn(true);
            var service = service();
            var request = new RegisterUserRequest("john@universum.api.br", "secret", "John");

            assertThatThrownBy(() -> service.register(request))
                    .isInstanceOf(EmailAlreadyInUseException.class)
                    .hasMessage("Email is already in use.");

            verify(users, never()).save(any());
        }
    }

    @Nested
    class Get {

        @Test
        void shouldReturnUser() {
            when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser()));

            UserResponse response = service().get(USER_ID);

            assertThat(response.id()).isEqualTo(USER_ID);
            assertThat(response.email()).isEqualTo("john@universum.api.br");
        }

        @Test
        void shouldFailWhenUserDoesNotExist() {
            when(users.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());
            var service = service();

            assertThatThrownBy(() -> service.get(NON_EXISTENT_ID))
                    .isInstanceOf(UserNotFoundException.class)
                    .hasMessage("User not found.");
        }
    }

    @Nested
    class ListAll {

        @Test
        void shouldMapAllUsersAndKeepPagination() {
            Pageable pageable = PageRequest.of(0, 20);
            when(users.findAll(pageable)).thenReturn(new PageImpl<>(List.of(
                    existingUser(), User.register("mary@universum.api.br", "encoded", "Mary")), pageable, 2));

            Page<UserResponse> page = service().list(pageable);

            assertThat(page.getContent()).extracting(UserResponse::email)
                    .containsExactly("john@universum.api.br", "mary@universum.api.br");
            assertThat(page.getTotalElements()).isEqualTo(2);
        }

        @Test
        void shouldAcceptSortByAllowedFields() {
            Pageable pageable = PageRequest.of(0, 20, Sort.by("name").and(Sort.by(Sort.Direction.DESC, "createdAt")));
            when(users.findAll(pageable)).thenReturn(Page.empty(pageable));

            assertThat(service().list(pageable)).isEmpty();
        }

        @Test
        void shouldRejectSortByUnknownOrSensitiveFieldWithoutQuerying() {
            for (String field : List.of("string", "password", "failedAttempts")) {
                Pageable pageable = PageRequest.of(0, 20, Sort.by(field));

                assertThatThrownBy(() -> service().list(pageable))
                        .isInstanceOf(InvalidSortException.class)
                        .hasMessageContaining("'%s'".formatted(field));
            }
            verify(users, never()).findAll(any(Pageable.class));
        }
    }

    @Nested
    class Update {

        @Test
        void shouldChangeEmailNameAndRoles() {
            User user = existingUser();
            when(users.findById(USER_ID)).thenReturn(Optional.of(user));
            when(users.existsByEmail("new@universum.api.br")).thenReturn(false);
            saveReturnsArgument();

            UserResponse response = service()
                    .update(USER_ID, new UpdateUserRequest("new@universum.api.br", "New Name", "ROLE_ADMIN"));

            assertThat(response.email()).isEqualTo("new@universum.api.br");
            assertThat(response.name()).isEqualTo("New Name");
            assertThat(response.roles()).isEqualTo("ROLE_ADMIN");
            verify(users).save(user);
        }

        @Test
        void shouldNotCheckEmailUniquenessWhenEmailIsUnchanged() {
            when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser()));
            saveReturnsArgument();

            UserResponse response = service().update(USER_ID,
                    new UpdateUserRequest("john@universum.api.br", "John Updated", User.DEFAULT_ROLE));

            verify(users, never()).existsByEmail(any());
            assertThat(response.name()).isEqualTo("John Updated");
        }

        @Test
        void shouldFailWhenNewEmailIsAlreadyInUse() {
            User user = existingUser();
            when(users.findById(USER_ID)).thenReturn(Optional.of(user));
            when(users.existsByEmail("taken@universum.api.br")).thenReturn(true);
            var service = service();
            var request = new UpdateUserRequest("taken@universum.api.br", "John", User.DEFAULT_ROLE);

            assertThatThrownBy(() -> service.update(USER_ID, request))
                    .isInstanceOf(EmailAlreadyInUseException.class)
                    .hasMessage("Email is already in use.");

            assertThat(user.getEmail()).isEqualTo("john@universum.api.br");
            verify(users, never()).save(any());
        }

        @Test
        void shouldFailWhenUserDoesNotExist() {
            when(users.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());
            var service = service();
            var request = new UpdateUserRequest("a@b.c", "John", User.DEFAULT_ROLE);

            assertThatThrownBy(() -> service.update(NON_EXISTENT_ID, request))
                    .isInstanceOf(UserNotFoundException.class)
                    .hasMessage("User not found.");
        }
    }

    @Nested
    class UpdateProfile {

        @Test
        void shouldChangeEmailAndNameButNeverRoles() {
            User user = UserFixtures.admin(USER_ID);
            when(users.findById(USER_ID)).thenReturn(Optional.of(user));
            when(users.existsByEmail("new@universum.api.br")).thenReturn(false);
            saveReturnsArgument();

            UserResponse response = service()
                    .updateProfile(USER_ID, new UpdateProfileRequest("new@universum.api.br", "New Name"));

            assertThat(response.email()).isEqualTo("new@universum.api.br");
            assertThat(response.name()).isEqualTo("New Name");
            assertThat(response.roles()).isEqualTo("ROLE_ADMIN");
        }

        @Test
        void shouldFailWhenNewEmailIsAlreadyInUse() {
            when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser()));
            when(users.existsByEmail("taken@universum.api.br")).thenReturn(true);
            var service = service();
            var request = new UpdateProfileRequest("taken@universum.api.br", "John");

            assertThatThrownBy(() -> service.updateProfile(USER_ID, request))
                    .isInstanceOf(EmailAlreadyInUseException.class);
            verify(users, never()).save(any());
        }
    }

    @Nested
    class Delete {

        @Test
        void shouldRemoveExistingUser() {
            User user = existingUser();
            when(users.findById(USER_ID)).thenReturn(Optional.of(user));

            service().delete(USER_ID);

            verify(users).delete(user);
        }

        @Test
        void shouldFailWhenUserDoesNotExist() {
            when(users.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());
            var service = service();

            assertThatThrownBy(() -> service.delete(NON_EXISTENT_ID))
                    .isInstanceOf(UserNotFoundException.class)
                    .hasMessage("User not found.");

            verify(users, never()).delete(any());
        }
    }
}
