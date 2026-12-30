"""Builds the jars: build.py <jdk 9..21> <folder with the libraries of a game> <output folder> [<jdk 25 or later> <client jar of Minecraft 26.1>]
(the last two for the jar of 26.1 and later).
The libraries (netty, gson, lwjgl 3) are found by name; `lib` holds Fabric's loader and Mixin, fetched on the first run.
`stubs` holds the signatures of the few Forge, game and LWJGL 2 classes named in the source; they do not go into the jars."""
import glob, os, subprocess, sys, tempfile, urllib.request, zipfile
jdk, libs, out = sys.argv[1:4]
new = sys.argv[4:6]
VERSION = '1.1'
here = os.path.dirname(os.path.abspath(__file__))
java = lambda d: glob.glob(os.path.join(here, d, '**', '*.java'), recursive=True)
find = lambda name: sorted(glob.glob(os.path.join(libs, '**', name), recursive=True))
MAVEN = 'https://maven.fabricmc.net/net/fabricmc/'
os.makedirs(os.path.join(here, 'lib'), exist_ok=True)
for name, url in (('fabric-loader.jar', 'fabric-loader/0.16.14/fabric-loader-0.16.14.jar'), ('sponge-mixin.jar', 'sponge-mixin/0.15.5+mixin.0.8.7/sponge-mixin-0.15.5+mixin.0.8.7.jar')):
    p = os.path.join(here, 'lib', name)
    if not os.path.exists(p): urllib.request.urlretrieve(MAVEN + url, p)
netty = find('netty-all-4.1*.jar')[-1:]
modern = list(netty)
for n in ('gson-2*.jar', 'lwjgl-3*.jar', 'lwjgl-opengl-3*.jar', 'lwjgl-glfw-3*.jar'): modern += [j for j in find(n) if 'natives' not in j][:1]
modern += glob.glob(os.path.join(here, 'lib', '*.jar'))

def build(kind, stubs, cp, sources, files, level, jdk=jdk, release='8'):
    with tempfile.TemporaryDirectory(dir=out) as t:
        s, classes = os.path.join(t, 's'), os.path.join(t, 'c')
        javac = [os.path.join(jdk, 'bin', 'javac'), '-proc:none', '-encoding', 'UTF-8', '--release', release, '-Xlint:-options', '-g:source,lines', '-XDstringConcat=inline']
        os.makedirs(s)
        if stubs: subprocess.run(javac + ['-d', s] + java(stubs), check=True)
        subprocess.run(javac + ['-cp', os.pathsep.join([s] + cp), '-d', classes] + java('src') + sources, check=True)
        jar = os.path.join(out, f'BetterDiscord-{VERSION}-{kind}.jar')
        with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
            def put(name, data): z.writestr(zipfile.ZipInfo(name, (2026, 12, 30, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)
            put('META-INF/MANIFEST.MF', b'Manifest-Version: 1.0\r\n\r\n')
            for name, path in files.items(): put(name, open(os.path.join(here, 'resources', path), 'rb').read())
            for f in sorted(glob.glob(os.path.join(classes, '**', '*.class'), recursive=True)):
                b = bytearray(open(f, 'rb').read())
                b[7] = level
                put(os.path.relpath(f, classes).replace(os.sep, '/'), bytes(b))
        print(jar, os.path.getsize(jar))

# Java 6: the class readers of the old loaders know no later one.
build('forge-1.6.4-1.12.2', 'stubs', netty, java('forge'), {'mcmod.info': 'mcmod.info'}, 50)
build('fabric-1.14.4-1.21.11', 'stubs-fabric', modern, java('fabric'), {'fabric.mod.json': 'fabric/fabric.mod.json', 'betterdiscord.mixins.json': 'fabric/betterdiscord.mixins.json'}, 52)
if new:
    game = [new[1]] + [j for n in ('netty-*.jar', 'gson-2*.jar', 'joml-*.jar', 'jspecify-*.jar', 'brigadier-*.jar', 'datafixerupper-*.jar', 'fastutil-*.jar', 'authlib-*.jar') for j in find(n)] + glob.glob(os.path.join(here, 'lib', '*.jar'))
    shared = [os.path.join(here, 'fabric', 'betterdiscord', 'fabric', n + '.java') for n in ('Wire', 'Reach', 'Colors')]
    build('fabric-26.1-26.3', None, game, java('fabric-26') + shared, {'fabric.mod.json': 'fabric-26/fabric.mod.json', 'betterdiscord.mixins.json': 'fabric-26/betterdiscord.mixins.json'}, 69, new[0], '25')
