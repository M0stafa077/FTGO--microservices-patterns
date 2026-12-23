package com.ftgo.accountingservice.account.eventstore;

import static com.ftgo.accountingservice.account.eventstore.generated.Tables.ACCOUNT_EVENTS;

import com.ftgo.accountingservice.account.entities.Account;
import com.ftgo.accountingservice.account.eventstore.generated.tables.records.AccountEventsRecord;
import com.ftgo.accountingservice.account.exceptions.AccountChangedConcurrentlyException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AccountEventStore {

  private final DSLContext database;
  private final AccountEventMapper mapper;

  public Optional<Account> findAccount(UUID accountId) {
    List<AccountEventsRecord> stream = database
      .selectFrom(ACCOUNT_EVENTS)
      .where(ACCOUNT_EVENTS.ACCOUNT_ID.eq(accountId))
      .orderBy(ACCOUNT_EVENTS.VERSION)
      .fetch();
    return stream.isEmpty() ? Optional.empty() : Optional.of(mapper.toAccount(stream));
  }

  public void append(Account account) {
    List<AccountEventsRecord> records = mapper.toNewRecords(account);
    if (records.isEmpty()) {
      return;
    }

    try {
      database.insertInto(ACCOUNT_EVENTS).set(records).execute();
    } catch (DuplicateKeyException exception) {
      throw new AccountChangedConcurrentlyException(account.getId(), exception);
    }
  }
}
