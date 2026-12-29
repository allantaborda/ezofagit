<p align="center">
  <img src="src/main/resources/com/allantaborda/ezofagit/images/ezofagit.jpg" alt="EzofaGit" width="280">
</p>

# EzofaGit

A Git client with a Java Swing interface, which works on top of the Git installed on your computer. It has an easy-to-use interface and useful features, such as protecting a branch from accidental changes.

## Features

- **Repositories:** keep a list of repositories, add existing ones, clone from a URL and filter the list.
- **Changes:** drag files between unstaged and staged, see the differences, commit and discard changes.
- **Branches:** create, switch, delete, merge and filter local and remote branches.
- **Remotes:** pull, push and update branches, with a choice of remote when there is more than one.
- **Conflicts:** abort a merge or a rebase, continue a rebase and get a warning before staging files that still have
  conflict markers.
- **History:** browse the last 200 commits of the current branch and open each one to see what it changed.
- **Protected branches:** block commit, merge, rebase, push and deletion on the branches you choose, which can then
  only receive commits pulled from the remote.
- **External tools:** open Git Bash (or the terminal, on Linux) and Gitk in the selected repository.
- **12 languages:** Dutch, English, Esperanto, French, German, Greek, Italian, Polish, Portuguese, Russian, Spanish and
  Ukrainian. The program opens in the system language, if available, or in English.

## Requirements

- Java 11 or later.
- Windows: [Git for Windows](https://gitforwindows.org/).
- Linux: Git and, optionally, Gitk, which is usually a separate package. Linux support is new and has not been tested
  on a real system yet; reports are welcome.

## Building

With [Maven](https://maven.apache.org/) installed:

```
mvn clean package
```

This runs the tests, which take a minute or two because they use the real Git in temporary repositories, and creates
`target/ezofagit.jar`. To skip the tests, add `-DskipTests`.

## Running

```
java -jar target/ezofagit.jar
```

The JAR file is self-contained and can be copied to any folder.

## User manual

The manual explains each window and operation of the program, with screenshots:

- [English](docs/ezofagit-manual-english.odt)
- [Português](docs/ezofagit-manual-portugu%C3%AAs.odt)

The files are in the OpenDocument format, which LibreOffice Writer and Microsoft Word can open.

## Protected branches

By default, the protection only applies inside EzofaGit. With the option **Create Git hooks when protecting a branch**,
in **Settings**, Git itself also refuses the changes, for example in a terminal. The hooks coexist with those that the
repository already has, but require Git 2.54 or later.

This protection avoids mistakes; it is not a security barrier, since whoever has access to the computer can remove it.
To enforce permissions, use the branch protection of your Git server.

## Files

EzofaGit saves its data in the user's home folder:

| File | Contents |
| --- | --- |
| `ezofagit-repos.txt` | Repositories, one per line; the first one is the default |
| `ezofagit-config.txt` | Settings |
| `ezofagit-protected-branches.txt` | Protected branches |

## Translations

The interface texts are in `src/main/resources/com/allantaborda/ezofagit/texts`, one file per language. Corrections by
native speakers are welcome.

## Credits

Created by Allan Taborda dos Santos and developed with the help of Claude Opus 5.6, an AI model by Anthropic.

## License

EzofaGit is free software, licensed under the [GNU General Public License, version 3](LICENSE).
