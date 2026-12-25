/*
 * Settings of the DDTube web app for Samsung TVs.
 *
 * apiKey: a YouTube Data API v3 key owned by the DDTube publisher. A key in a web page is public
 * by design, so it must be restricted in Google Cloud to this site's address (HTTP referrer) and
 * to the YouTube Data API. Without a key the app says so; it never shows made-up content.
 * NEVER put an OAuth client secret here.
 */
window.DDTUBE_CONFIG = {
  apiKey: '',
  stage: 'Development version'
};
