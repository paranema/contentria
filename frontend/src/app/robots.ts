import type { MetadataRoute } from 'next';

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        userAgent: '*',
        allow: '/',
        disallow: ['/admin', '/dashboard', '/login', '/signup', '/password', '/api/'],
      },
    ],
    sitemap: 'https://www.contentria.com/sitemap.xml',
  };
}
