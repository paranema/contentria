const SkeletonHeader = () => {
  return (
    <header className="border-b border-gray-200/80 bg-white">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
        <div className="flex items-center gap-2.5">
          <div className="h-7 w-7 animate-pulse rounded-md bg-gray-200" />
          <div className="h-6 w-28 animate-pulse rounded-md bg-gray-200" />
        </div>
        <div className="flex items-center gap-2">
          <div className="h-9 w-16 animate-pulse rounded-lg bg-gray-200" />
          <div className="h-9 w-20 animate-pulse rounded-lg bg-gray-200" />
        </div>
      </div>
    </header>
  );
};

export default SkeletonHeader;
