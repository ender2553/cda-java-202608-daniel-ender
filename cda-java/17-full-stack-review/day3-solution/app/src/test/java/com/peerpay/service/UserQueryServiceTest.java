package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.Role;
import com.peerpay.dto.AdminUserView;
import com.peerpay.dto.MeResponse;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.UserSummary;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserQueryServiceTest {

    @Mock UserRepository userRepository;
    @InjectMocks UserQueryService service;

    private static AppUser appUser(long id) {
        return new AppUser(id, "user_" + id, "First", "Last", "u" + id + "@example.test", Role.USER, false, Instant.EPOCH);
    }

    // ---- me ----

    @Test
    void meReturnsOnlyTheSafeFields() {
        when(userRepository.findById(7)).thenReturn(Optional.of(new AppUser(7, "alice_01", "Alice", "Adams",
                "alice@example.test", Role.USER, true, Instant.EPOCH)));

        MeResponse me = service.me(7);

        assertThat(me).isEqualTo(new MeResponse(7, "alice_01", "Alice", Role.USER, true));
    }

    @Test
    void aTokenForAUserThatNoLongerExistsIsAnInvalidSession() {
        when(userRepository.findById(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.me(9)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.status().value()).isEqualTo(401);
            assertThat(e.code()).isEqualTo("UNAUTHENTICATED");
        });
    }

    // ---- search (FR-17) ----

    @Test
    void searchPassesTheTextAndTheLimitOfTenToTheRepository() {
        List<UserSummary> found = List.of(new UserSummary("demo_bob", "Bob", "B"));
        when(userRepository.searchByHandlePrefix("de", 10)).thenReturn(found);

        assertThat(service.searchHandles("de")).isSameAs(found);
    }

    @ParameterizedTest(name = "[{0}] is refused with 400")
    @NullSource
    @ValueSource(strings = {"", "a", "abcdefghijklmnopqrstu", "ab\u0000"})
    void searchTextOutsideTwoToTwentyCharactersOrWithNulIsA400(String q) {
        assertThatThrownBy(() -> service.searchHandles(q)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.status().value()).isEqualTo(400);
            assertThat(e.code()).isEqualTo("VALIDATION_FAILED");
            assertThat(e.getMessage()).isEqualTo("Search for 2 to 20 characters.");
        });
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest(name = "[{0}] is accepted as literal text")
    @ValueSource(strings = {"%%", "__", "a%", "\\\\", "abcdefghijklmnopqrst"})
    void wildcardCharactersAndTheBoundaryLengthsAreAllowedAndPassedThroughUnchanged(String q) {
        service.searchHandles(q);

        verify(userRepository).searchByHandlePrefix(q, 10);
    }

    // ---- admin list (FR-18) ----

    @Test
    void theAdminListMapsToAViewWithNoHashAndUsesPageSizeTwentyPlusOne() {
        when(userRepository.searchForAdmin("", 21, 0)).thenReturn(List.of(appUser(1), appUser(2)));

        PageResponse<AdminUserView> page = service.listUsers("", 0);

        assertThat(page.items()).hasSize(2);
        assertThat(page.items().get(0)).isEqualTo(new AdminUserView(1, "user_1", "First", "Last", "u1@example.test",
                Role.USER, false, Instant.EPOCH));
        assertThat(page.hasNext()).isFalse();
        assertThat(page.page()).isZero();
    }

    @Test
    void anExtraRowMeansThereIsANextPageAndItIsNotReturned() {
        List<AppUser> rows = IntStream.rangeClosed(1, 21).mapToObj(UserQueryServiceTest::appUser).toList();
        when(userRepository.searchForAdmin("", 21, 20)).thenReturn(rows);

        PageResponse<AdminUserView> page = service.listUsers("", 1);

        assertThat(page.items()).hasSize(20);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.page()).isEqualTo(1);
    }

    @Test
    void theAdminListPageIsClampedAndANullSearchMeansEverything() {
        when(userRepository.searchForAdmin(anyString(), anyInt(), anyLong())).thenReturn(List.of());

        assertThat(service.listUsers(null, -5).page()).isZero();
        verify(userRepository).searchForAdmin("", 21, 0);
        assertThat(service.listUsers("x", Integer.MAX_VALUE).page()).isEqualTo(100_000);
        verify(userRepository).searchForAdmin("x", 21, 2_000_000L);
    }

    @Test
    void aTooLongOrNulSearchTextIsA400() {
        assertThatThrownBy(() -> service.listUsers("x".repeat(101), 0)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.listUsers("a\u0000b", 0)).isInstanceOf(ApiException.class);
        verifyNoInteractions(userRepository);
    }
}
