# Android runtime source

This project builds its Android application from the independent
[OpenCode Mobile project](https://github.com/Eslamasabry/opencode-mobile-next).

- Upstream revision: `c9ef9ec15ebe5d4c4f1e3cdf6c82680f388adeb4`
- Upstream license: MIT (copyright Eslam Sabry, 2026).
- Build workflow: `.github/workflows/android.yml`
- Local app ID applied by the workflow: `dev.ike.opencodemobile`
- Launcher name applied by the workflow: `OpenCode Mobile`

The workflow checks out that exact upstream revision, applies this repository's
Android application ID and launcher label, builds the ARM64 Android APK, and
publishes it as a GitHub Actions artifact. The upstream source is fetched during
the build; it is not copied wholesale into this small repository.

This is an independent community app and is not an official OpenCode release.
The upstream MIT license text is reproduced below. The upstream checkout also
retains its own `THIRD_PARTY_NOTICES.md` and bundled notices during the build.

## MIT License

Copyright (c) 2026 Eslam Sabry

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
