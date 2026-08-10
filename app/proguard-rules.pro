# R8 keep rules for the release build.
#
# Deliberately short: every library this app reflects through ships its own consumer rules, and they
# are already on the classpath. Retrofit keeps its service interfaces and the `Signature` attribute
# its converter reads return types from; kotlinx.serialization keeps the `Companion` field and the
# `serializer()` that both the JSON converter and Navigation's type-safe routes look up; OkHttp and
# Play services ship theirs the same way. `app/build/outputs/mapping/release/configuration.txt` is
# the full set R8 actually ran with, so check there before adding anything here.

# Obfuscated stack traces still name a file and a line, which is what makes a release crash report
# retraceable against `mapping.txt`. Not in AGP's defaults, so it has to be asked for.
-keepattributes SourceFile,LineNumberTable
# The source file name is the one thing above that leaks the original class name back; renaming it
# to a constant keeps the line numbers without undoing the obfuscation.
-renamesourcefileattribute SourceFile
