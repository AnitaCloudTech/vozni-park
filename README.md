# Vozni park – Projekat 2 (indeks 355/2026)

Domen: **vozni park** (neparan indeks). Poslednja cifra je c = 5, pa važe ova pravila:

| Parametar | Formula | Vrednost |
|---|---|---|
| Prag za servis | 5.000 + c × 1.000 km | **10.000 km** od poslednjeg servisa |
| Najduži termin | 3 + (c mod 4) dana | **4 dana** |
| Kapacitet | 10 + c vozila | **15 vozila** (ne računaju se otpisana) |
| Dodatno pravilo | c neparno | **najviše 2 aktivne rezervacije po korisniku** |

```
vozni-park-355/
├── db/              schema.sql (zajednička za A i B), data.sql, create-database.sql, reset-loadtest.sql
├── part-a/          Deo A – JDBC + Jersey (Grizzly) + Jackson + HikariCP, bez Springa
├── part-b/          Deo B – Spring Boot 3.3 + Spring Data JPA + Validation + springdoc
├── load-client/     klijent za opterećenje (ExecutorService, 50 paralelnih zahteva)
├── scripts/         setup baze, test opterećenja, smoke test, brojanje linija
├── logs/            logovi testova konkurentnosti (predaju se)
├── docs/            DOKUMENTACIJA.md
└── requests.http    svi zahtevi, rade nad oba dela
```

---

## 1. Priprema na Zorin OS-u

Zorin je baziran na Ubuntu-u, pa sve ide preko `apt`:

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven mysql-server curl jq git
sudo systemctl enable --now mysql

java -version     # treba 17 ili noviji
mvn -v
```

IDE po izboru:
- **NetBeans** za Deo A: `sudo snap install netbeans --classic`
- **IntelliJ IDEA Community** za Deo B: `sudo snap install intellij-idea-community --classic`
- **VS Code** kao alternativa: `sudo snap install code --classic`, plus ekstenzije „Extension Pack for Java“ i „REST Client“

## 2. Baza

```bash
cd vozni-park-355
chmod +x scripts/*.sh
./scripts/setup-db.sh
```

Skripta pravi baze `vozni_park_355` i `vozni_park_355_test` i korisnika `vp355` sa lozinkom `vp355pass`, pa učitava šemu i test podatke. Možeš da je pokreneš ponovo kad god želiš čistu bazu.

Ručna provera:

```bash
mysql -u vp355 -pvp355pass vozni_park_355 -e "SELECT id, registration, status FROM vehicles;"
```

## 3. Build

```bash
mvn -f part-a/pom.xml package
mvn -f load-client/pom.xml package
mvn -f part-b/pom.xml package          # pokreće i testove (traži test bazu iz koraka 2)
# ili sve odjednom iz korena:  mvn package
# bez testova:                 mvn -f part-b/pom.xml package -DskipTests
```

## 4. Pokretanje

### Deo A (port 8081)

```bash
java -jar part-a/target/vozni-park-a.jar                          # pesimistički (podrazumevano)
java -Dapp.lock-mode=none        -jar part-a/target/vozni-park-a.jar
java -Dapp.lock-mode=optimistic  -jar part-a/target/vozni-park-a.jar
java -Ddb.isolation=SERIALIZABLE -Dapp.lock-mode=none -jar part-a/target/vozni-park-a.jar
```

U NetBeans-u: *File → Open Project → part-a*, pa **Run**. Ide preko `exec-maven-plugin`.
Alternativa iz terminala je `mvn -f part-a/pom.xml exec:java -Dapp.lock-mode=none`.

API je na `http://localhost:8081/api/vehicles`.

### Deo B (port 8082)

```bash
java -jar part-b/target/vozni-park-b.jar                             # pesimistički
java -jar part-b/target/vozni-park-b.jar --app.lock-mode=optimistic
# ili: mvn -f part-b/pom.xml spring-boot:run -Dspring-boot.run.arguments=--app.lock-mode=optimistic
```

- Swagger UI: http://localhost:8082/swagger-ui.html
- API: `http://localhost:8082/api/vehicles`
- Hibernate SQL upiti se vide u konzoli (`org.hibernate.SQL: DEBUG`).

## 5. Isti zahtevi nad oba dela

```bash
./scripts/smoke-test.sh http://localhost:8081/api    # Deo A mora biti pokrenut
./scripts/smoke-test.sh http://localhost:8082/api    # Deo B mora biti pokrenut
```

Skripta proverava statuse i sadržaj odgovora: 200/201/204, 400, 404, 409 i ProblemDetail format. Ista skripta mora da prođe nad oba dela.

Isti zahtevi postoje i u `requests.http`. Za drugi deo samo promeni `@baseUrl`. Fajl radi u IntelliJ-u i u VS Code-u sa REST Client ekstenzijom.

## 6. Test konkurentnosti

Server **ne treba** pokretati ručno, skripta ga sama podiže u traženom režimu i gasi ga posle testa.

```bash
./scripts/run-all-loadtests.sh           # A: none, pessimistic, optimistic | B: pessimistic, optimistic (+ dodatni)
./scripts/run-loadtest.sh a none         # pojedinačno
./scripts/run-loadtest.sh b optimistic
REQUESTS=100 ./scripts/run-loadtest.sh a pessimistic
```

Logovi se upisuju u `logs/part-<a|b>-<mode>.log`. Svaki log sadrži broj uspešnih (201) i odbijenih (409) zahteva, a na kraju i stanje izvučeno direktno iz MySQL-a.

## 7. Testovi Dela B

```bash
mvn -f part-b/pom.xml test
```

| Test | Šta proverava |
|---|---|
| `VehicleRepositoryTest`, `ReservationRepositoryTest` | `@DataJpaTest` nad pravim MySQL-om: validate šeme, Specification, JPQL, EntityGraph |
| `VehicleControllerTest` | `@WebMvcTest`: statusi, validacija, ProblemDetail |
| `PessimisticReservationConcurrencyTest`, `OptimisticReservationConcurrencyTest` | Integracioni testovi: 20 niti za isto vozilo (prolazi tačno 1) i isti korisnik za 5 vozila (prolaze tačno 2) |
| `ServiceThresholdTest` | Prag od 10.000 km; pada ako se parametar promeni |

## 8. Brojanje linija za poređenje A/B

```bash
./scripts/count-lines.sh
```


## Česti problemi

| Problem | Rešenje |
|---|---|
| `Access denied for user 'vp355'` | Nije pokrenut `setup-db.sh`. |
| `Public Key Retrieval is not allowed` | URL mora da sadrži `allowPublicKeyRetrieval=true` (već je podešeno). |
| Port je zauzet | `sudo lsof -i :8081`, pa `kill <pid>`. |
| `Schema-validation: missing table` | Šema nije učitana. Ponovo pokreni `./scripts/setup-db.sh`. |
