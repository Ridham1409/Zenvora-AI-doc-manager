export const SHOW_TESTIMONIALS = false;

export const PLAY_STORE_URL = 'https://play.google.com/store/apps/details?id=com.xpeartz.zenvora';
export const CONTACT_EMAIL = 'help@xpeartz.com';
export const COMPANY_WEBSITE = 'https://www.xpeartz.com';

export interface ToolItem {
  id: string;
  name: string;
  description: string;
  category: 'PDF' | 'Image & Forms' | 'Organise & OCR';
  featured?: boolean;
  iconKey:
    | 'merge'
    | 'split'
    | 'compress'
    | 'jpgToPdf'
    | 'pdfToJpg'
    | 'edit'
    | 'pages'
    | 'photoResize'
    | 'signResize'
    | 'imgCompress'
    | 'ocr'
    | 'rotate'
    | 'lock'
    | 'watermark'
    | 'reorder'
    | 'crop';
}

export interface ZenAiDemoItem {
  id: string;
  language: string;
  languageNative: string;
  prompt: string;
  reply: string;
  fileName: string;
  folder: string;
  fileMeta: string;
}

const COMMON_TOOLS: ToolItem[] = [
  {
    id: 'merge-pdf',
    name: 'Merge PDF',
    description: 'Combine multiple PDF scans into one ordered document.',
    category: 'PDF',
    featured: true,
    iconKey: 'merge',
  },
  {
    id: 'split-pdf',
    name: 'Split PDF',
    description: 'Extract specific page ranges into separate PDF files.',
    category: 'PDF',
    featured: true,
    iconKey: 'split',
  },
  {
    id: 'compress-pdf',
    name: 'Compress PDF',
    description: 'Reduce PDF file size locally while keeping text crisp.',
    category: 'PDF',
    featured: true,
    iconKey: 'compress',
  },
  {
    id: 'jpg-to-pdf',
    name: 'JPG to PDF',
    description: 'Turn camera photos or gallery scans into clean PDFs.',
    category: 'PDF',
    featured: true,
    iconKey: 'jpgToPdf',
  },
  {
    id: 'pdf-to-jpg',
    name: 'PDF to JPG',
    description: 'Export individual PDF pages as shareable high-clarity images.',
    category: 'PDF',
    featured: true,
    iconKey: 'pdfToJpg',
  },
  {
    id: 'edit-pdf',
    name: 'Edit PDF',
    description: 'Annotate, fill details, and update PDF pages offline.',
    category: 'PDF',
    featured: true,
    iconKey: 'edit',
  },
  {
    id: 'add-remove-pages',
    name: 'Add / Remove Pages',
    description: 'Insert new scans or delete unwanted blank pages fast.',
    category: 'PDF',
    featured: true,
    iconKey: 'pages',
  },
  {
    id: 'photo-resize',
    name: 'Photo Resize',
    description: 'Resize photos to exact KB and dimensions for portals.',
    category: 'Image & Forms',
    featured: true,
    iconKey: 'photoResize',
  },
  {
    id: 'signature-resize',
    name: 'Signature Resize',
    description: 'Trim and resize signatures to strict KB and pixel specs.',
    category: 'Image & Forms',
    featured: true,
    iconKey: 'signResize',
  },
  {
    id: 'image-compress',
    name: 'Image Compress',
    description: 'Shrink JPG and PNG photos to exact KB targets offline.',
    category: 'Image & Forms',
    featured: true,
    iconKey: 'imgCompress',
  },
  {
    id: 'ocr-text',
    name: 'OCR Text',
    description: 'Extract searchable text from scans right on your phone.',
    category: 'Organise & OCR',
    featured: true,
    iconKey: 'ocr',
  },
  {
    id: 'rotate-pdf',
    name: 'Rotate PDF',
    description: 'Fix upside-down or sideways scanned pages in one tap.',
    category: 'PDF',
    featured: true,
    iconKey: 'rotate',
  },
  {
    id: 'reorder-pages',
    name: 'Reorder PDF Pages',
    description: 'Drag pages into the exact order required before sharing.',
    category: 'PDF',
    iconKey: 'reorder',
  },
  {
    id: 'extract-pages',
    name: 'Extract Pages',
    description: 'Pull out single certificates from multi-page PDF bundles.',
    category: 'PDF',
    iconKey: 'split',
  },
  {
    id: 'lock-pdf',
    name: 'Lock PDF with Password',
    description: 'Protect bank statements and IDs with AES password encryption.',
    category: 'PDF',
    iconKey: 'lock',
  },
  {
    id: 'unlock-pdf',
    name: 'Unlock PDF',
    description: 'Remove known passwords from your own legal PDFs or bills.',
    category: 'PDF',
    iconKey: 'lock',
  },
  {
    id: 'add-watermark',
    name: 'Add Watermark',
    description: 'Mark ID copies with custom text before sharing.',
    category: 'PDF',
    iconKey: 'watermark',
  },
  {
    id: 'page-numbers',
    name: 'Add Page Numbers',
    description: 'Number multi-page applications and legal attachments.',
    category: 'PDF',
    iconKey: 'pages',
  },
  {
    id: 'pdf-sign',
    name: 'Sign PDF',
    description: 'Place your saved signature onto forms without printing.',
    category: 'PDF',
    iconKey: 'signResize',
  },
  {
    id: 'crop-pdf',
    name: 'Crop PDF Margins',
    description: 'Trim dark scanner borders and extra whitespace cleanly.',
    category: 'PDF',
    iconKey: 'crop',
  },
  {
    id: 'grayscale-pdf',
    name: 'Grayscale PDF',
    description: 'Convert colour scans to crisp print-ready black & white.',
    category: 'PDF',
    iconKey: 'compress',
  },
  {
    id: 'png-to-pdf',
    name: 'PNG to PDF',
    description: 'Bundle receipts and screenshots into a single PDF.',
    category: 'PDF',
    iconKey: 'jpgToPdf',
  },
  {
    id: 'pdf-to-png',
    name: 'PDF to PNG',
    description: 'Export crisp lossless PNG images from PDF documents.',
    category: 'PDF',
    iconKey: 'pdfToJpg',
  },
  {
    id: 'text-to-pdf',
    name: 'Text to PDF',
    description: 'Save notes or plain text declarations as formatted PDFs.',
    category: 'PDF',
    iconKey: 'edit',
  },
  {
    id: 'pdf-metadata',
    name: 'Rename & Clean Metadata',
    description: 'Give scans clean titles before uploading to portals.',
    category: 'Organise & OCR',
    iconKey: 'edit',
  },
  {
    id: 'passport-crop',
    name: 'Passport Photo Crop',
    description: 'Frame standard passport & visa photo aspect ratios.',
    category: 'Image & Forms',
    iconKey: 'crop',
  },
  {
    id: 'dpi-converter',
    name: 'DPI & Pixel Resizer',
    description: 'Match exact width × height dimensions for online forms.',
    category: 'Image & Forms',
    iconKey: 'photoResize',
  },
  {
    id: 'image-format',
    name: 'JPG ↔ PNG Converter',
    description: 'Switch image formats to meet strict portal rules.',
    category: 'Image & Forms',
    iconKey: 'imgCompress',
  },
  {
    id: 'batch-rename',
    name: 'Batch Rename Files',
    description: 'Clean up dozens of IMG_ files in one local pass.',
    category: 'Organise & OCR',
    iconKey: 'reorder',
  },
  {
    id: 'duplicate-finder',
    name: 'Duplicate File Finder',
    description: 'Spot repeated Downloads copies and free phone space.',
    category: 'Organise & OCR',
    iconKey: 'pages',
  },
  {
    id: 'id-card-merge',
    name: 'Front + Back ID Combine',
    description: 'Place front and back of an ID card onto one neat page.',
    category: 'Image & Forms',
    iconKey: 'merge',
  },
  {
    id: 'searchable-pdf',
    name: 'OCR Searchable Index',
    description: 'Index document headings locally for instant offline search.',
    category: 'Organise & OCR',
    iconKey: 'ocr',
  },
];

export const GLOBAL_CONTENT = {
  brand: {
    name: 'Zenvora',
    maker: 'Xpeartz',
    tagline: 'Private, 100% on-device AI document manager and 30+ PDF tools for Android. Zero cloud uploads.',
    copyright: '© 2026 Zenvora · Made by Xpeartz',
  },
  nav: {
    links: [
      { label: 'App UI', href: '#app-showcase' },
      { label: 'Features', href: '#features' },
      { label: 'Tools', href: '#tools' },
      { label: 'Zen AI', href: '#zen-ai' },
      { label: 'Pricing', href: '#pricing' },
      { label: 'FAQ', href: '#faq' },
    ],
    cta: 'Get on Google Play',
  },
  hero: {
    badge: '100% ON-DEVICE AI · ZERO CLOUD UPLOADS · GDPR COMPLIANT',
    headlineLine1: 'Your Documents, Organised by',
    headlineHighlight: 'AI.',
    headlineLine2: 'Zero Cloud Uploads.',
    subtext:
      'Adobe and CamScanner upload your private scans to their cloud. Zenvora auto-sorts your files, compresses PDFs to exact size, and gives you 30+ tools—100% on your Android phone.',
    primaryCta: 'Get it on Google Play',
    secondaryCta: 'Explore real app UI',
    trustItems: ['Zero cloud uploads', 'No account required', 'Works 100% offline'],
    orbitCards: {
      topLeft: 'Passport.pdf → Identity ✓',
      topRight: 'File compressed to 250 KB ✓',
      bottomLeft: '3 PDFs merged ✓',
      bottomRightTitle: 'Zen AI',
      bottomRightBody: "Found Driver's License",
    },
    marqueeChips: [
      'Passport',
      "Driver's License",
      'Tax Returns (W-2)',
      'Lease Agreement',
      'Receipts',
      'Medical Records',
      'Signature Scan',
      'Invoices',
    ],
  },
  beforeAfter: {
    headingLead: 'From messy Downloads to',
    headingHighlight: 'organised in seconds.',
    subtext:
      'Stop scrolling through endless generic downloads when you need a passport, tax form, or lease agreement right now.',
    before: {
      label: 'BEFORE',
      title: 'Phone Downloads',
      badge: 'Files lost: 100+',
      files: [
        { name: 'IMG_2043.jpg', meta: '3.4 MB · Unknown scan' },
        { name: 'scan(3).pdf', meta: '2.1 MB · Unsorted contract' },
        { name: 'final_final.pdf', meta: '1.8 MB · Duplicate?' },
        { name: 'TAX-2025-W2.pdf', meta: '4.2 MB · Downloads' },
        { name: 'Screenshot_8812.png', meta: '1.1 MB · Unfiled receipt' },
      ],
    },
    after: {
      label: 'AFTER',
      title: 'Zenvora Smart Vault',
      badge: 'Sorted automatically',
      folders: [
        { name: 'Identity', count: "Passport, Driver's License, National ID", color: '#2F6BFF' },
        { name: 'Taxes & Legal', count: 'W-2, 1099, Rental Lease Agreements', color: '#22C7A9' },
        { name: 'Finance', count: 'Bank statements, Invoices, Receipts', color: '#1D4ED8' },
        { name: 'Family Vault', count: 'Vaccination cards, Family Insurance', color: '#5B9BFF' },
      ],
    },
  },
  stats: [
    { value: 30, suffix: '+', label: 'PDF tools', detail: 'Merge, split, compress, edit & more' },
    { value: 100, suffix: '%', label: 'on-device', detail: 'Every scan and sort runs locally' },
    { value: 0, suffix: ' KB', label: 'uploaded', detail: 'No cloud storage, zero tracking telemetry' },
    {
      value: 100,
      suffix: '%',
      label: 'private',
      detail: 'GDPR & CCPA compliant by design',
    },
  ],
  featureRows: [
    {
      id: 'auto-sort',
      chip: 'Smart Auto-Sort',
      headingLead: 'Auto-sorts every document',
      headingHighlight: 'on your phone.',
      description:
        'Zenvora scans your Downloads and Documents folders, classifies by filename first, and falls back to on-device OCR of the document heading.',
      bullets: [
        'Filename matching first for lightning-fast indexing',
        'On-device heading OCR fallback when names are cryptically labeled',
        'Auto-files into Identity, Legal, Taxes, Finance, and custom folders',
      ],
    },
    {
      id: 'govt-forms',
      chip: 'Exact File Optimizer',
      headingLead: 'Compress PDFs & photos to',
      headingHighlight: 'exact KB limits.',
      description:
        'Compress visa photos, signatures, and legal PDFs to strict upload constraints without uploading your identity to sketchy web converters.',
      bullets: [
        'Target exact KB/MB limits for embassies, portals, and email attachments',
        'Real-time dimension and file size preview before saving',
        'Zero cloud leakage, protecting sensitive identity credentials',
      ],
    },
    {
      id: 'pdf-toolkit',
      chip: 'PDF Toolkit',
      headingLead: '30+ PDF & image tools',
      headingHighlight: 'in one offline app.',
      description:
        'Merge PDFs, split pages, compress large scans, convert JPG ↔ PDF, edit text, or add and remove pages without installing separate apps.',
      bullets: [
        'Merge, split, compress, rotate, and reorder PDF pages',
        'Instant JPG ↔ PDF conversion and image resizing',
        'Add or remove pages and edit PDFs completely offline',
      ],
    },
    {
      id: 'family-folders',
      chip: 'Vault + PIN Lock',
      headingLead: 'Dedicated confidential folders',
      headingHighlight: 'behind your PIN.',
      description:
        'Keep each family member’s passport, license, medical files, and tax returns neatly separated, star favourite docs, and lock sensitive folders with a PIN.',
      bullets: [
        'Separate folders per family member or client for quick sharing',
        'Star favourite documents and search across OCR text',
        'PIN lock protects private IDs even if someone borrows your phone',
      ],
    },
  ],
  toolsSection: {
    headingLead: 'Every tool you need.',
    headingHighlight: 'One app.',
    subtext:
      'All 30+ document, PDF, and image tools run directly on your Android hardware with zero uploads.',
    viewAllLabel: 'View all 30+ tools',
    collapseLabel: 'Show flagship 12 tools',
  },
  tools: COMMON_TOOLS,
  howItWorks: {
    headingLead: 'How Zenvora works',
    headingHighlight: 'in 3 simple steps.',
    steps: [
      {
        num: '01',
        title: 'Allow file access',
        description: 'Grant local storage access to Downloads and Documents on your Android phone.',
      },
      {
        num: '02',
        title: 'Zenvora scans & sorts on-device',
        description: 'Classifies by filename first and falls back to local OCR heading recognition.',
      },
      {
        num: '03',
        title: 'Find, edit & share instantly',
        description: 'Search OCR text, ask Zen AI, resize for forms, or share cleanly in seconds.',
      },
    ],
    caption: 'Your documents never leave your phone.',
  },
  zenAi: {
    badge: '100% On-Device Neural Search',
    headingLead: 'Just ask.',
    headingHighlight: 'Zen AI finds it.',
    description:
      'Ask naturally in plain English. Zen AI searches your local folders and OCR text directly on your phone hardware, with zero third-party cloud uploads.',
    languages: ['English', 'Natural Language', 'Offline Neural'],
    demos: [
      {
        id: 'auto-insurance',
        language: 'English',
        languageNative: 'English',
        prompt: 'Find my car insurance policy',
        reply: "Found Auto_Insurance_Policy_2026.pdf in Finance folder.",
        fileName: 'Auto_Insurance_Policy_2026.pdf',
        folder: 'Finance · Policies',
        fileMeta: 'Matched via local OCR heading (0 KB uploaded)',
      },
      {
        id: 'w2-tax',
        language: 'English',
        languageNative: 'English',
        prompt: 'Where is my 2025 W-2 tax statement?',
        reply: 'Retrieved W2_Tax_Statement_2025.pdf from Taxes folder.',
        fileName: 'W2_Tax_Statement_2025.pdf',
        folder: 'Taxes · Legal',
        fileMeta: 'Matched via on-device filename & OCR',
      },
      {
        id: 'passport-receipt',
        language: 'English',
        languageNative: 'English',
        prompt: "Show my passport renewal fee receipt",
        reply: "Opened Passport_Renewal_Receipt.pdf locally from Identity.",
        fileName: 'Passport_Renewal_Receipt.pdf',
        folder: 'Identity · Passports',
        fileMeta: 'PIN-protected family vault',
      },
    ] as ZenAiDemoItem[],
  },
  privacy: {
    heading: 'Your files stay yours.',
    subtext:
      'Zenvora is engineered from day one so your personal documents never leave your Android phone.',
    pillars: [
      {
        title: '100% On-device processing',
        description:
          'Auto-sorting, OCR text indexing, PDF tools, and photo resizing execute locally on your phone hardware.',
      },
      {
        title: 'Zero cloud uploads',
        description:
          'We never send your passports, licenses, tax returns, or contracts to external cloud AI APIs or remote servers.',
      },
      {
        title: 'PIN-protected vault',
        description:
          'Lock private identity and family folders behind a biometric or PIN lock. Complete privacy even if someone holds your phone.',
      },
    ],
    policyLinkLabel: 'Read our Privacy Policy',
  },
  pricing: {
    headingLead: 'Zero cost today.',
    headingHighlight: 'Grandfathered forever.',
    subtext: 'Claim full Pro & AI access 100% free during our public launch before subscriptions start at $19.99/year.',
    plans: [
      {
        id: 'free',
        name: 'Standard',
        originalPrice: null,
        price: '$0',
        period: 'always free',
        badge: null,
        recommended: false,
        urgencyText: null,
        description: 'Essential offline document tools.',
        features: [
          'Smart auto-sort (filename + local OCR)',
          'All 30+ PDF and photo KB resize tools',
          'Offline on-device processing',
          'Standard document search',
          'Light, non-intrusive ads',
        ],
        cta: 'Get started free',
      },
      {
        id: 'pro',
        name: 'Founder VIP Pass',
        originalPrice: '$19.99',
        price: '$0',
        period: 'Free during launch',
        badge: 'Limited Founder Offer',
        recommended: true,
        urgencyText: '⚡ Save $19.99 · Free for public launch users',
        description: 'Lock in full Pro status for free before $19.99/yr paid tier goes live.',
        features: [
          '100% FREE during launch (Saves $19.99/year)',
          'Grandfathered VIP status before paywall',
          'All 30+ PDF & Photo KB resize tools',
          'Offline Zen AI Assistant',
          'PIN-protected family folders & smart vault',
          '100% local on-device neural AI (0 KB uploaded)',
          'Zero cloud tracking · GDPR & CCPA private',
        ],
        cta: 'Claim Free Founder Pass',
      },
    ],
    footnote: 'Transparent launch policy: 100% on-device core tools remain free for early adopters. Future updates will introduce optional cloud team sync tiers at $1.99/mo.',
  },
  socialProof: {
    placeholderReviews: [
      {
        id: 'review-1',
        quote: '{{REAL_REVIEW_1}}',
        author: '{{REAL_REVIEWER_1_NAME}}',
        role: '{{REAL_REVIEWER_1_CITY}}',
      },
      {
        id: 'review-2',
        quote: '{{REAL_REVIEW_2}}',
        author: '{{REAL_REVIEWER_2_NAME}}',
        role: '{{REAL_REVIEWER_2_CITY}}',
      },
    ],
    founderNote: {
      badge: 'Privacy-First Architecture by Xpeartz',
      quote:
        'We built Zenvora because scanning a passport or compressing a contract shouldn’t require surrendering your personal data to Big Tech cloud servers. Every tool in Zenvora executes locally on your Android handset.',
      author: 'Ridham',
      role: 'Founder, Xpeartz',
      photoPlaceholderLabel: 'Ridham · Xpeartz',
    },
  },
  ctaBanner: {
    heading: "Ready? Take back your document privacy with Zenvora.",
    subtext:
      'Auto-sort your phone, compress PDFs to exact size, and keep 30+ offline document tools in your pocket—completely on-device.',
    buttonLabel: 'Get it on Google Play',
    qrLabel: 'Available on Google Play',
    qrSubLabel: 'com.xpeartz.zenvora',
  },
  faq: {
    headingLead: 'Frequently asked',
    headingHighlight: 'questions.',
    items: [
      {
        question: 'Is Zenvora free to use?',
        answer:
          'Yes. Zenvora is free to download and use with light ads, including smart auto-sort, Zen AI, and all 30+ PDF and image tools. Early adopters lock in permanent Founder access before any subscription paywall.',
      },
      {
        question: 'Are my files uploaded to cloud servers?',
        answer:
          'No. Never. Your documents stay strictly on your Android device. Zenvora does not upload your files to cloud servers and does not use any third-party AI APIs.',
      },
      {
        question: 'How is Zenvora better than Adobe Scan or CamScanner?',
        answer:
          'Unlike Adobe Scan and CamScanner, which upload your scans to remote cloud servers and lock tools behind expensive $10–$15/month subscriptions, Zenvora processes 100% on-device with zero subscriptions for core tools.',
      },
      {
        question: 'Does it work completely offline?',
        answer:
          'Yes. Auto-sorting, OCR search, Zen AI, photo & PDF resizing, and all 30+ PDF tools run locally on your device hardware without requiring an internet connection.',
      },
      {
        question: 'Is Zenvora GDPR and CCPA compliant?',
        answer:
          'Yes. Zenvora is compliant by architecture: because your files never leave your device and no personal data is collected or transmitted, data leakage is structurally impossible.',
      },
      {
        question: 'How does the Founder Free Pass work?',
        answer:
          'Zenvora is currently 100% free for early adopters during our public launch. Later, an optional cloud sync tier will be introduced at $19.99/year, but launch users lock in their core offline access forever!',
      },
    ],
  },
  footer: {
    newsletterTitle: 'Product updates',
    newsletterPlaceholder: 'Enter your email',
    newsletterButton: 'Notify me',
    columns: {
      product: [
        { label: 'Features', href: '#features' },
        { label: 'Tools', href: '#tools' },
        { label: 'Zen AI', href: '#zen-ai' },
        { label: 'Pricing', href: '#pricing' },
      ],
      legal: [
        { label: 'Privacy Policy', route: '/privacy-policy' as const },
        { label: 'Terms of Use', route: '/terms' as const },
        { label: 'Delete Account', route: '/delete-account' as const },
      ],
    },
  },
  legalPages: {
    reviewBanner:
      'LEGAL NOTICE: Zenvora operates with an on-device architecture. All core functions execute locally.',
    privacy: {
      title: 'Privacy Policy',
      updated: 'Last updated: November 2026',
      sections: [
        {
          heading: '1. On-Device Document Processing',
          body: 'Zenvora by Xpeartz processes your documents, filenames, OCR heading extraction, PDF edits, and Zen AI queries strictly on your Android device. Your documents are never uploaded to Xpeartz servers or sent to third-party AI APIs.',
        },
        {
          heading: '2. Account & Sign-In Information',
          body: 'Using local file tools does not require uploading files. If you sign in, Zenvora supports Google Sign-In or Mobile OTP authentication solely for account authorization.',
        },
        {
          heading: '3. Advertising & Subscriptions',
          body: 'The Free tier displays non-intrusive ads to support development. Zenvora Pro removes ads via standard Google Play Billing.',
        },
        {
          heading: '4. Your Rights & Contact',
          body: 'Because your files remain on your device, uninstalling the app or clearing local storage removes all local app data immediately. Inquiries: help@xpeartz.com.',
        },
      ],
    },
    terms: {
      title: 'Terms of Use',
      updated: 'Last updated: November 2026',
      sections: [
        {
          heading: '1. License & Permitted Use',
          body: 'Xpeartz grants you a personal, non-exclusive, revocable license to use the Zenvora Android application for managing and editing your personal documents on your device.',
        },
        {
          heading: '2. User Responsibility for Local Backups',
          body: 'Because Zenvora does not upload or store copies of your documents on remote cloud servers, you remain responsible for maintaining your own backups of original files.',
        },
        {
          heading: '3. Subscriptions',
          body: 'Subscriptions renew automatically unless cancelled through Google Play account settings prior to the billing date.',
        },
        {
          heading: '4. Contact',
          body: 'Contact support at help@xpeartz.com.',
        },
      ],
    },
    deleteAccount: {
      title: 'Delete Account & Data Request',
      updated: 'Play Store Account Deletion Portal · Xpeartz',
      intro:
        'Your documents are stored solely on your Android phone and are never uploaded to Zenvora servers. Use this form if you signed in and want Xpeartz to delete your account record.',
    },
  },
};

export const INDIA_CONTENT = {
  ...GLOBAL_CONTENT,
  brand: {
    ...GLOBAL_CONTENT.brand,
    tagline: 'Smart on-device document manager and 30+ file tools for Android. Made in India by Xpeartz.',
  },
  hero: {
    ...GLOBAL_CONTENT.hero,
    badge: 'MADE IN INDIA · 100% ON-DEVICE AI · ZERO CLOUD UPLOADS',
    headlineLine1: 'Your Documents, Organised by',
    headlineHighlight: 'AI.',
    headlineLine2: 'Private by Design.',
    subtext:
      'Zenvora auto-sorts your files, resizes photos for government forms and gives you 30+ PDF tools, all on your phone. Nothing ever leaves your device.',
    marqueeChips: [
      'Made in India 🇮🇳',
      'Aadhaar Safe',
      'PAN Card',
      '10th & 12th Marksheet',
      'SSC / UPSC 50 KB Photo',
      '20 KB Signature',
      'Driving License',
      'Ration Card',
      'Zero Cloud Uploads',
      'Offline Zen AI',
      'PIN-Protected Vault',
      '30+ PDF Tools',
    ],
    orbitCards: {
      topLeft: 'Aadhaar.pdf → Identity ✓',
      topRight: 'Photo resized to 48 KB ✓',
      bottomLeft: '3 PDFs merged ✓',
      bottomRightTitle: 'Zen AI',
      bottomRightBody: "Found Ridham's license",
    },
    trustItems: [
      'Works 100% in Airplane Mode ✈️',
      'Zero Cloud Uploads · No Servers',
      'Aadhaar & PAN Safe Vault',
      '100% Govt Portal Compliant',
    ],
  },
  beforeAfter: {
    ...GLOBAL_CONTENT.beforeAfter,
    subtext: 'Stop scrolling through cryptic filenames when you need an ID or marksheet right now.',
    before: {
      label: 'BEFORE',
      title: 'Phone Downloads',
      badge: 'Files lost: 100+',
      files: [
        { name: 'IMG_2043.jpg', meta: '3.4 MB · Unknown' },
        { name: 'scan(3).pdf', meta: '2.1 MB · Unsorted' },
        { name: 'final_final.pdf', meta: '1.8 MB · Duplicate?' },
        { name: 'DOC-20250912-WA0014.pdf', meta: '4.2 MB · Downloads' },
        { name: 'Screenshot_8812.png', meta: '1.1 MB · Unfiled' },
      ],
    },
    after: {
      label: 'AFTER',
      title: 'Zenvora Smart Vault',
      badge: 'Sorted automatically',
      folders: [
        { name: 'Identity', count: 'Aadhaar, PAN, Licence', color: '#2F6BFF' },
        { name: 'Education', count: '10th & 12th Marksheets', color: '#22C7A9' },
        { name: 'Finance', count: 'Bank passbook, GST bills', color: '#1D4ED8' },
        { name: 'Family', count: "Ridham's License, Parent IDs", color: '#5B9BFF' },
      ],
    },
  },
  stats: [
    { value: 30, suffix: '+', label: 'PDF tools', detail: 'Merge, split, compress, edit & more' },
    { value: 100, suffix: '%', label: 'on-device', detail: 'Every scan and sort runs locally' },
    { value: 0, suffix: '', label: 'files uploaded', detail: 'No cloud storage, no third-party AI' },
    {
      value: 3,
      suffix: '',
      label: 'languages',
      detail: 'ગુજરાતી · हिन्दी · English',
    },
  ],
  featureRows: [
    GLOBAL_CONTENT.featureRows[0],
    {
      id: 'govt-forms',
      chip: 'Govt Form Tools',
      headingLead: 'Exact-KB photo & signature',
      headingHighlight: 'for Indian forms.',
      description:
        'Resize passport photos and scanned signatures to strict portal KB limits with live output size preview before you save.',
      bullets: [
        'Target exact KB limits (e.g. 20 KB signature, 50 KB photo)',
        'Live file size and dimension preview right on screen',
        'Zero image upload, keeping your photo private on Android',
      ],
    },
    GLOBAL_CONTENT.featureRows[2],
    GLOBAL_CONTENT.featureRows[3],
  ],
  zenAi: {
    badge: 'Runs on your device',
    headingLead: 'Just ask.',
    headingHighlight: 'Zen AI finds it.',
    description:
      'Ask naturally in Gujarati, Hindi, or English. Zen AI searches your local folders and OCR text directly on your phone, with zero third-party cloud uploads.',
    languages: ['ગુજરાતી', 'हिन्दी', 'English'],
    demos: [
      {
        id: 'gujarati',
        language: 'Gujarati',
        languageNative: 'ગુજરાતી',
        prompt: 'Ridham nu license batav',
        reply: "Found Ridham's Driving Licence in Family → Ridham.",
        fileName: 'Ridham_Driving_License.pdf',
        folder: 'Family · Identity',
        fileMeta: 'Matched via local filename & OCR',
      },
      {
        id: 'hindi',
        language: 'Hindi',
        languageNative: 'हिन्दी',
        prompt: 'मेरा 10th ka marksheet dikhao',
        reply: 'Here is your Class 10 Marksheet from Education.',
        fileName: 'Class_10_Marksheet_Board.pdf',
        folder: 'Education',
        fileMeta: 'Matched via on-device OCR heading',
      },
      {
        id: 'english',
        language: 'English',
        languageNative: 'English',
        prompt: "Give me Ridham's license",
        reply: "Opened Ridham's Driving Licence locally (0 KB uploaded).",
        fileName: 'Ridham_Driving_License.pdf',
        folder: 'Family · Identity',
        fileMeta: 'PIN-protected family folder',
      },
    ],
  },
  pricing: {
    headingLead: 'Zero cost today.',
    headingHighlight: 'Grandfathered forever.',
    subtext: 'Claim full Pro & AI access 100% free during our public launch before subscriptions start at ₹999.',
    plans: [
      {
        id: 'free',
        name: 'Standard',
        originalPrice: null,
        price: '₹0',
        period: 'always free',
        badge: null,
        recommended: false,
        urgencyText: null,
        description: 'Essential offline document tools.',
        features: [
          'Smart auto-sort (filename + local OCR)',
          'All 30+ PDF and photo KB resize tools',
          'Offline on-device processing',
          'Standard document search',
          'Light, non-intrusive ads',
        ],
        cta: 'Get started free',
      },
      {
        id: 'pro',
        name: 'Founder VIP Pass',
        originalPrice: '₹999',
        price: '₹0',
        period: 'Free during launch',
        badge: 'Limited Founder Offer',
        recommended: true,
        urgencyText: '⚡ Save ₹999 · Free for public launch users',
        description: 'Lock in full Pro status for free before ₹999/yr paid tier goes live.',
        features: [
          '100% FREE during launch (Saves ₹999/year)',
          'Grandfathered VIP status before paywall',
          'All 30+ PDF & Government KB resize tools',
          'Zen AI in English, Hindi & Gujarati',
          'PIN-protected family folders & smart vault',
          '100% local on-device neural AI (0 KB uploaded)',
          'Zero cloud tracking · Total privacy',
        ],
        cta: 'Claim Free Founder Pass',
      },
    ],
    footnote: 'Transparent launch policy: 100% on-device core tools remain free for early adopters. Future updates will introduce optional cloud team sync tiers at ₹999/yr.',
  },
  privacy: {
    heading: '100% On-Device Sovereign Privacy. Zero Foreign Cloud Leaks.',
    subtext: 'Your Aadhaar, PAN card, marksheets, and bank passbooks never leave your phone hardware. Zero cloud uploads, zero AI data mining.',
    pillars: [
      {
        title: 'Airplane Mode Verified ✈️',
        description: 'Every auto-sort, search, resize, and PDF tool works completely offline. Switch off Wi-Fi & mobile data to verify: 0 bytes uploaded.',
      },
      {
        title: 'Safe CamScanner Alternative 🛡️',
        description: 'Banned and foreign scanner apps send your data to overseas cloud servers. Zenvora is 100% engineered and held on your handset in India.',
      },
      {
        title: 'Aadhaar & PAN Vault with PIN Lock 🔒',
        description: 'Hardware-backed biometric fingerprint and 6-digit PIN encryption ensure your sensitive family papers remain confidential.',
      },
    ],
    policyLinkLabel: 'Read Sovereign Privacy Policy',
  },
  socialProof: {
    ...GLOBAL_CONTENT.socialProof,
    founderNote: {
      badge: 'Built in Bharat by Xpeartz',
      quote:
        'A student preparing for UPSC or an ordinary citizen uploading an Aadhaar card shouldn’t have their privacy exploited by foreign cloud apps. Zenvora is our promise of sovereign, uncompromised document privacy for every Indian.',
      author: 'Ridham',
      role: 'Founder, Xpeartz',
      photoPlaceholderLabel: 'Ridham · Xpeartz',
    },
  },
  faq: {
    headingLead: 'Frequently asked',
    headingHighlight: 'questions.',
    items: [
      {
        question: 'Why is Zenvora safer than CamScanner or Adobe Scan for Indians?',
        answer:
          'CamScanner and foreign scanner apps upload your raw scans, Aadhaar numbers, and PAN cards to remote cloud servers abroad where data can be scanned or leaked. Zenvora operates on a 100% on-device architecture: your documents NEVER leave your Android handset, and all 30+ PDF and AI tools run strictly on your local phone processor with zero cloud transmission.',
      },
      {
        question: 'Is the photo and signature resizer guaranteed for SSC, UPSC, and IBPS online forms?',
        answer:
          'Yes. Zenvora’s Exact-KB engine is calibrated specifically against the strict image specifications of Indian government job and entrance exam portals (SSC CGL/CHSL/MTS, UPSC, IBPS, Railways RRB, NTA NEET/JEE, State PSCs). It outputs exact 20 KB signatures and 50 KB photos without stretching, blur, or watermarks.',
      },
      {
        question: 'Is Zenvora free?',
        answer:
          'Yes. Zenvora is free to download and use with light ads, including smart auto-sort, Zen AI, and all 30+ PDF and image tools. Zenvora Pro is ₹99/month if you prefer an ad-free experience.',
      },
      {
        question: 'Are my files uploaded?',
        answer:
          'No. Never. Your documents stay on your Android device. Zenvora does not upload your files to cloud servers and does not use any third-party AI API.',
      },
      {
        question: 'Does it work offline?',
        answer:
          'Yes. Auto-sorting, OCR search, Zen AI, government-form photo & signature resizing, and all 30+ PDF tools run locally on your device without needing an internet connection.',
      },
      {
        question: 'Which languages are supported?',
        answer:
          'Zen AI understands natural document requests in Gujarati (ગુજરાતી), Hindi (हिन्दी), and English, including everyday mixed phrasing like “Ridham nu license batav” or “मेरा 10th ka marksheet dikhao”.',
      },
      {
        question: 'How does the Founder Free Pass work?',
        answer:
          'Zenvora is currently 100% free for early adopters during our public launch. Later, an optional Pro cloud/team tier will be priced at ₹999/year, but early adopters lock in their core access for free!',
      },
      {
        question: 'Is my data safe?',
        answer:
          'Yes. Because all document processing happens on-device and sensitive family folders can be protected with a PIN lock, your documents remain under your direct physical control. Login uses Google or Mobile OTP only.',
      },
    ],
  },
};

export type SiteContentType = typeof GLOBAL_CONTENT;

export function getSiteContent(region: 'global' | 'india'): SiteContentType {
  return region === 'india' ? INDIA_CONTENT : GLOBAL_CONTENT;
}

// Default export for backward compatibility
export const SITE_CONTENT: SiteContentType = INDIA_CONTENT;
