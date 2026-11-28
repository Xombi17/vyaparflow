// Adds the Google sign-in redirect scheme from the iOS OAuth client ID (public identifier, supplied via env).
// iOS client ID looks like 1234-abcd.apps.googleusercontent.com; its reversed form is the URL scheme.
module.exports = ({ config }) => {
  const id = process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID || '';
  const suffix = '.apps.googleusercontent.com';
  if (!id.endsWith(suffix)) return config;
  const scheme = `com.googleusercontent.apps.${id.slice(0, -suffix.length)}`;
  return { ...config, ios: { ...config.ios, infoPlist: { ...config.ios.infoPlist, CFBundleURLTypes: [{ CFBundleURLSchemes: [scheme] }] } } };
};
