export default function Logo({ size = "md" }) {
  const sizes = {
    sm: { img: 24, text: "text-base" },
    md: { img: 32, text: "text-lg"   },
    lg: { img: 48, text: "text-3xl"  },
  };
  const s = sizes[size] || sizes.md;

  return (
    <div className="flex items-center gap-2">
      <img src="/logo.svg" alt="CashFlow IQ logo" width={s.img} height={s.img} />
      <span className={`font-extrabold tracking-tight ${s.text}`}>
        <span className="text-white">CashFlow</span>
        <span className="text-indigo-400"> IQ</span>
      </span>
    </div>
  );
}
