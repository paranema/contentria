const SkeletonMain = () => {
  return (
    <div className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-6 flex flex-col gap-4 border-b border-gray-200/80 pb-4 sm:flex-row sm:items-end sm:justify-between">
          <div className="space-y-2">
            <div className="h-3.5 w-24 animate-pulse rounded bg-indigo-100" />
            <div className="h-7 w-44 animate-pulse rounded-md bg-gray-200" />
            <div className="h-4 w-64 animate-pulse rounded-md bg-gray-100" />
          </div>
          <div className="h-9 w-44 animate-pulse rounded-xl bg-gray-200" />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          {Array.from({ length: 8 }).map((_, index) => (
            <div
              key={index}
              className="flex flex-col overflow-hidden rounded-2xl border border-gray-200/80 bg-white"
            >
              <div className="aspect-video w-full animate-pulse bg-gray-100" />
              <div className="space-y-3 p-4">
                <div className="flex items-center gap-2">
                  <div className="h-6 w-6 animate-pulse rounded-full bg-gray-200" />
                  <div className="h-4 w-24 animate-pulse rounded bg-gray-200" />
                </div>
                <div className="h-5 w-4/5 animate-pulse rounded bg-gray-200" />
                <div className="h-4 w-full animate-pulse rounded bg-gray-100" />
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default SkeletonMain;
