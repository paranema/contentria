import { ImageResponse } from 'next/og';
import { readFile } from 'node:fs/promises';
import { join } from 'node:path';

export const alt = 'Contentria';
export const size = {
  width: 1200,
  height: 630,
};
export const contentType = 'image/png';

export default async function OpenGraphImage() {
  const iconBuffer = await readFile(join(process.cwd(), 'public', 'contentria-icon.png'));
  const iconSrc = `data:image/png;base64,${iconBuffer.toString('base64')}`;

  return new ImageResponse(
    <div
      style={{
        width: '100%',
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'linear-gradient(135deg, #ffffff 0%, #eef2ff 55%, #e0e7ff 100%)',
        position: 'relative',
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 28,
        }}
      >
        {}
        <img
          src={iconSrc}
          width={116}
          height={116}
          alt="Contentria logo"
          style={{
            borderRadius: 24,
          }}
        />
        <div
          style={{
            fontSize: 84,
            fontWeight: 800,
            letterSpacing: '-0.03em',
            color: '#111827',
          }}
        >
          Contentria
        </div>
      </div>

      <div
        style={{
          marginTop: 28,
          fontSize: 30,
          fontWeight: 500,
          color: '#4b5563',
        }}
      >
        Write, Share, and Connect
      </div>
    </div>,
    {
      ...size,
    }
  );
}
