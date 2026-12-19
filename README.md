![Permission Guard](https://raw.githubusercontent.com/MahinBro001238/PermissionGuard/main/Banner.png)

## **Brief Overview**
Permission Guard is just a simple permission manager for Minecraft servers. It allows server owners to assign permissions to players. A lot of permissions can be assigned to a player using the groups feature. The permissions set for a player or a group can be modified in the `data.yml` file.

## **Minecraft Version And Server Software**
This plugin was built for all Minecraft versions between 26.4.1 and 1.7.10 running on Bukkit, Spigot and Paper and Purpur. It may or may not work on other server softwares or versions. It should work on forks of Paper such as Purpur and Pufferfish, though it has not been tested on them.

## **Configuration of data.yml**
All the data about permissions and groups are stored within this file. Initially this file is empty.

### **Groups**

A group is a set of predefined permissions. If a group is assigned to a player, the player will recieve permission as they are defined in that group. To create a group, create a YAML structure like this:

```yaml
groups:
  admin:
    weight: 10
    permissions:
      admin.permission1: true
      admin.permission2: false
```

The weight of a group defines the hierarchy for how the plugin handles permissions when a player has multiple groups and those groups have different values for the same permission. Normally, a group which is meant for server developers or moderators should have a higher weight than a group meant for staff members or player. A group with weight 0 is the default group meaning whenever a player joins the server for the first time, they will be assigned that particular group automatically. You can still manually revoke even the default group from a player and you do not need to have a default group.

### **Players**

To configure the permissions of a player, create a YAML structure like this:

```yaml
players:
  bb44c61f-8f4a-3c6d-9b12-f1e5ffe1cc66:
    name: MahinBro
    groups:
      - group1
      - group2
      - group_default
    permissions:
      example.permission1: true
      example.permission2: false
```

Here `bb44c61f-8f4a-3c6d-9b12-f1e5ffe1cc66` is the UUID of the player. A UUID is a unqiue key given to every minecraft account which does not change even when the player changes their username for which the configuration of a player is stored against their UUID. The `name` field is just to help you identify where `MahinBro` is the name of the player as trying to identify to which player a UUID belongs to is very difficult. The `groups` field contains a list of all the groups that the player has. For example if a player has `groups` that look like:

```yaml
groups:
  - moderator
  - admin
  - group_default
```

where group `admim` has a higher weight than group `moderator`, you don't need to place `admin` above `moderator` so that the higher priority `admin` group can overwrite mutual permission with group `moderator`. The plugin will assign the permissions according to the weight of their groups.
In this example, group `group_default` has a weight of 0 for meaning it is the default group which it is automatically added to the list of groups. You can still remove it if you don't want a playet to have the default group.

### **Wildcard**

For example if you have permissions like:

- server.permission1
- server.permission2
- server.special_permissions.a
- server.special_permissions.b
- server.special_permissions.c
- server.special_permissions.d

and you want to set the all the special permissions to true, instead of having to manually set them to true one by one, you can use a wildcard `*` like:

```yaml
permissions:
  - server.special_permissions.*: true
```

however if you have more permissions under the `server.special_permissions` parent like:

- server.special_permissions.e
- server.special_permissions.f.permission1
- server.special_permissions.f.permission2

they will also be set to true. If you don't want that you can use something like:

```yaml
permissions:
  - server.special_permissions.*: true
  - server.special_permissions.e: false
  - server.special_permissions.f.*: false
```

Note: You can only use one wildcard in every command

Warning: If you do this same thing but you change the order of the permissions like:

```yaml
permissions:
  - server.special_permissions.e: false
  - server.special_permissions.*: true
  - server.special_permissions.f.*: false
```

the `server.special_permissions.e` will actually be set to `true`. This is because the first line sets the permission to `false` however the second line sets it back to `true`. Ordering in groups does not matter however ordering in permissions (for both a group and permissions for a indivisual player) when using a wildcard matters.

## **Permissions**
| Permission | Description | Who has it by default |
|---|---|---|
| `permissionguard.pg` | Allows the player to receive update notifications | Operators only |

Permission Guard does not add any commands in this release. You must configure permissions by editing the `data.yml`.


## **Support**
For support or questions, join my discord server: https://discord.gg/8yrbGUCFFD

## **License**
Licensed under the Apache License 2.0

## **Other Projects**
Check out other cool stuff I made at https://modrinth.com/user/MahinBro001238
