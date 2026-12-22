# Basement

A self-hosted web app for storing and streaming your own music collection.

![Album library with the player running](docs/albums.png)

## Features

- Upload MP3 and M4A files; artist, album, year, genre, track number and cover are read from their tags
- Review files before they are added, with duplicates and unreadable files flagged
- Import files copied straight to the server's `temp` folder
- Browse albums, search by title or artist, filter by genre
- Random mix on the home page, and lock-screen controls on devices that support them
- Replace or remove covers, download albums as a ZIP
- Invitation-only sign-up, with separate roles for uploading tracks, editing covers and managing users
- Dark and light themes, and a responsive layout for phones

![Album page](docs/album.png)

## Getting started

You need JDK 17 or newer and Maven.

```bash
mvn clean package
java -jar target/radio-2.4.jar
```

Open <http://localhost:8080>.

### First sign-in

No default password is included. When the database has no users, the app creates an administrator named `root` and prints a random password to standard output:

```
Created administrator 'root' with password: ...
```

To choose your own, set it before the first start:

```bash
read -rs ADMIN_PASSWORD && export ADMIN_PASSWORD
java -jar target/radio-2.4.jar
```

You can change the password later under **Settings**, which is also where you find your invitation link. Each link works once.

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `ADMIN_USERNAME` | `root` | Name of the first administrator |
| `ADMIN_PASSWORD` | random | Password of the first administrator |
| `passwd` | empty | Password of the embedded H2 database; set it before the first start and keep it the same afterwards |
| `port` | `8080` | HTTP port |

Other settings, such as the 500 MB upload limit, are in [`application.properties`](src/main/resources/application.properties).

The app stores everything in the directory it is started from. Back up these folders, and do not commit them:

| Folder | Contents |
| --- | --- |
| `data/` | Database |
| `media/` | Audio files |
| `cover/` | Album covers |
| `temp/` | Files waiting to be imported |

## Docker Compose

The compose file runs the built jar from `./app` and expects an external network called `workgroup`, meant for a reverse proxy. It does not publish a port itself.

```bash
mvn clean package
mkdir -p app && cp target/radio-2.4.jar app/
docker network create workgroup
docker compose up -d
docker compose logs radio-app   # shows the generated password
```

## Security

- Use HTTPS through a reverse proxy if the app is reachable from the internet.
- The H2 database console is off by default. The `dev` profile turns it on for local connections only, so do not use that profile in production.

## Built with

Java 17, Spring Boot 4, Spring Security, Thymeleaf, Spring Data JPA, Liquibase, H2, jaudiotagger and jQuery.

## License

[MIT](LICENSE). Bundled third-party files, such as jQuery and the League Gothic font, keep their own licenses.
