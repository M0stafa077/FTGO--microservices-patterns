package com.ftgo.orderservice.restaurant;

import com.ftgo.orderservice.exception.InvalidInputException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "restaurants")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Restaurant implements Persistable<UUID> {

  private static final int NAME_MAX_LENGTH = 100;

  @Id
  private UUID id;

  private String name;

  private Instant createdAt;

  private Instant updatedAt;

  @ElementCollection
  @CollectionTable(
    name = "restaurant_menu_items",
    joinColumns = @JoinColumn(name = "restaurant_id")
  )
  @OrderColumn(name = "position")
  private List<MenuItem> menuItems = new ArrayList<>();

  @Transient
  @Getter(AccessLevel.NONE)
  private boolean isNew;

  private Restaurant(UUID id, String name, List<MenuItem> menuItems, Instant now) {
    this.id = id;
    this.name = name;
    this.menuItems = new ArrayList<>(menuItems);
    this.createdAt = now;
    this.updatedAt = now;
    this.isNew = true;
  }

  public static Restaurant replicate(UUID id, String name, List<MenuItem> menuItems, Instant now) {
    String trimmed = name.strip();
    if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
      throw new InvalidInputException(
        "restaurant.invalid_name",
        "A restaurant name must have 1 to " + NAME_MAX_LENGTH + " characters.",
        List.of()
      );
    }
    return new Restaurant(id, trimmed, menuItems, now);
  }

  public List<MenuItem> getMenuItems() {
    return List.copyOf(menuItems);
  }

  public Optional<MenuItem> findMenuItem(String menuItemId) {
    return menuItems
      .stream()
      .filter(item -> item.getId().equals(menuItemId))
      .findFirst();
  }

  public void reviseMenu(List<MenuItem> revised, Instant now) {
    this.menuItems = new ArrayList<>(revised);
    this.updatedAt = now;
  }

  @Override
  public boolean isNew() {
    return isNew;
  }

  @PostLoad
  @PostPersist
  void markPersisted() {
    this.isNew = false;
  }
}
