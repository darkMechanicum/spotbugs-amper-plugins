This is a very raw implementation of a spotbugs Amper plugin.
It is implemented as an example/showcase for Amper plugins.

To launch spotbugs plugin, run `./amper task :sample-project:check@spotbugs-plugin`.

**Warning**: Used Amper version (0.10.0-dev-3644) has a bug that prevents spotbugs
from loading required classes in order to work. As soon as fix will be released,
I will update the version (basically, next/soonish dev version).

**See**:
1. Spotbugs: https://spotbugs.github.io/
2. Amper: https://amper.org/
3. Amper Plugins: https://amper.org/latest/user-guide/plugins/overview/