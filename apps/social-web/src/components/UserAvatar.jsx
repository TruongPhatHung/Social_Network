import { useEffect, useState } from 'react';
import { mediaService } from '../services/mediaService';
import './UserAvatar.css';

export function UserAvatar({ name = '?', avatarMediaId, size = 'md', className = '' }) {
  const [imgFailed, setImgFailed] = useState(false);

  useEffect(() => {
    setImgFailed(false);
  }, [avatarMediaId]);

  const initial = ((name || '?').trim()[0] || '?').toUpperCase();
  const src = avatarMediaId ? mediaService.getMediaUrlById(avatarMediaId) : null;
  const classes = 'user-avatar user-avatar-' + size + (className ? ' ' + className : '');

  if (src && !imgFailed) {
    return (
      <div className={classes}>
        <img
          src={src}
          alt={name || 'Avatar'}
          className="user-avatar-img"
          onError={() => setImgFailed(true)}
        />
      </div>
    );
  }

  return <div className={classes}>{initial}</div>;
}
