package com.example.data.local

object SampleDataSeeder {
    suspend fun seedIfNeeded(repository: TailorRepository) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val c1Id = repository.saveClient(
            ClientEntity(
                name = "يوسف بن علي",
                phone = "+213555123456",
                address = "حي القصبة، الجزائر",
                notes = "يفضّل قماش الصوف الإيطالي وقصّة مريحة عند الكتفين",
                createdAt = now - 35 * dayMs,
                isSample = true
            )
        )
        val c2Id = repository.saveClient(
            ClientEntity(
                name = "سلمى المنصوري",
                phone = "+213661987654",
                address = "شارع الحرية، وهران",
                notes = "تفضّل التطريز الذهبي التقليدي والياقة الملكية",
                createdAt = now - 20 * dayMs,
                isSample = true
            )
        )
        val c3Id = repository.saveClient(
            ClientEntity(
                name = "كريم بوزيد",
                phone = "+213770456789",
                address = "وسط المدينة، قسنطينة",
                notes = "مقاسات بدلة رسمية للعمل والزفاف",
                createdAt = now - 10 * dayMs,
                isSample = true
            )
        )

        val m1Id = repository.saveMeasurement(
            MeasurementEntity(
                clientId = c1Id,
                category = "MEN",
                garmentTemplate = "JELLABA",
                recordedAt = now - 30 * dayMs,
                totalLength = 142.0,
                shoulder = 47.0,
                chest = 104.0,
                waist = 92.0,
                hip = 103.0,
                sleeveLength = 63.0,
                armCircumference = 35.0,
                wrist = 18.0,
                neck = 41.0,
                backLength = 45.0,
                notes = "توسيع طفيف في الأكمام",
                isSample = true
            )
        )
        val m2Id = repository.saveMeasurement(
            MeasurementEntity(
                clientId = c2Id,
                category = "WOMEN",
                garmentTemplate = "CAFTAN",
                recordedAt = now - 18 * dayMs,
                totalLength = 152.0,
                shoulder = 39.0,
                chest = 94.0,
                waist = 76.0,
                hip = 102.0,
                sleeveLength = 60.0,
                armCircumference = 30.0,
                wrist = 16.0,
                neck = 35.0,
                backLength = 40.0,
                notes = "قفطان مخملي طويل مع حزام",
                isSample = true
            )
        )
        val m3Id = repository.saveMeasurement(
            MeasurementEntity(
                clientId = c3Id,
                category = "MEN",
                garmentTemplate = "SUIT",
                recordedAt = now - 9 * dayMs,
                totalLength = 76.0,
                shoulder = 46.0,
                chest = 100.0,
                waist = 86.0,
                hip = 98.0,
                sleeveLength = 64.0,
                armCircumference = 34.0,
                wrist = 17.5,
                neck = 40.0,
                backLength = 44.0,
                trouserLength = 105.0,
                thigh = 58.0,
                knee = 42.0,
                ankleHem = 36.0,
                crotchRise = 27.0,
                notes = "بنطلون بقصة عصرية ضيقة نسبياً",
                isSample = true
            )
        )

        val d1Id = repository.saveDesign(
            DesignEntity(
                clientId = c2Id,
                title = "قفطان كحلي مطرز بالذهبي",
                bodyType = "FEMALE",
                garmentCut = "CAFTAN",
                collarStyle = "ROYAL",
                sleeveStyle = "FLARED",
                buttonStyle = "GOLD_SFIFA",
                pocketStyle = "HIDDEN",
                lengthStyle = "FLOOR",
                embroideryStyle = "ZOUAK_GOLD",
                fabricColorHex = "#1B2A41",
                fabricPattern = "BROCADE",
                createdAt = now - 15 * dayMs,
                isSample = true
            )
        )
        val d2Id = repository.saveDesign(
            DesignEntity(
                clientId = c3Id,
                title = "بدلة رسمية كحلية كلاسيكية",
                bodyType = "MALE",
                garmentCut = "SUIT",
                collarStyle = "NOTCH_LAPEL",
                sleeveStyle = "TAILORED",
                buttonStyle = "DOUBLE_BREASTED",
                pocketStyle = "WELT",
                lengthStyle = "STANDARD",
                embroideryStyle = "NONE",
                fabricColorHex = "#1F3452",
                fabricPattern = "PINSTRIPE",
                createdAt = now - 8 * dayMs,
                isSample = true
            )
        )

        val o1Id = repository.saveOrder(
            OrderEntity(
                clientId = c1Id,
                measurementId = m1Id,
                garmentType = "جلابة صوفية فاخرة",
                status = "FITTING",
                fittingDate = now + 1 * dayMs,
                deliveryDate = now + 4 * dayMs,
                fabricCost = 6500.0,
                liningCost = 1200.0,
                buttonsCost = 400.0,
                threadCost = 200.0,
                embroideryCost = 1500.0,
                laborCost = 4000.0,
                sellingPrice = 19500.0,
                notes = "تسليم قبل المناسبة بيومين",
                createdAt = now - 12 * dayMs,
                isSample = true
            )
        )
        val o2Id = repository.saveOrder(
            OrderEntity(
                clientId = c2Id,
                measurementId = m2Id,
                designId = d1Id,
                garmentType = "قفطان مطرز بالذهبي",
                status = "IN_TAILORING",
                fittingDate = now + 2 * dayMs,
                deliveryDate = now - 1 * dayMs, // Overdue demo alert
                fabricCost = 11000.0,
                liningCost = 2000.0,
                buttonsCost = 1200.0,
                zippersCost = 300.0,
                threadCost = 400.0,
                embroideryCost = 4500.0,
                laborCost = 7000.0,
                sellingPrice = 36000.0,
                notes = "عناية خاصة بتطريز الصدر",
                createdAt = now - 14 * dayMs,
                isSample = true
            )
        )
        val o3Id = repository.saveOrder(
            OrderEntity(
                clientId = c3Id,
                measurementId = m3Id,
                designId = d2Id,
                garmentType = "بدلة رجالية قطعتين",
                status = "DELIVERED",
                fittingDate = now - 5 * dayMs,
                deliveryDate = now - 2 * dayMs,
                fabricCost = 9000.0,
                liningCost = 1800.0,
                buttonsCost = 600.0,
                zippersCost = 350.0,
                threadCost = 250.0,
                laborCost = 6500.0,
                sellingPrice = 28000.0,
                notes = "تم التسليم بنجاح",
                createdAt = now - 25 * dayMs,
                isSample = true
            )
        )

        repository.addPayment(
            PaymentEntity(
                clientId = c1Id,
                orderId = o1Id,
                amount = 8000.0,
                paidAt = now - 12 * dayMs,
                method = "CASH",
                isDeposit = true,
                note = "عربون الجلابة",
                isSample = true
            )
        )
        repository.addPayment(
            PaymentEntity(
                clientId = c2Id,
                orderId = o2Id,
                amount = 15000.0,
                paidAt = now - 14 * dayMs,
                method = "TRANSFER",
                isDeposit = true,
                note = "دفعة أولى للقفطان",
                isSample = true
            )
        )
        repository.addPayment(
            PaymentEntity(
                clientId = c3Id,
                orderId = o3Id,
                amount = 28000.0,
                paidAt = now,
                method = "CASH",
                isDeposit = false,
                note = "سداد كامل للبدلة",
                isSample = true
            )
        )

        repository.saveCatalogModel(
            CatalogModelEntity(
                title = "قفطان مخملي ملكي مطرز",
                category = "CAFTAN",
                designId = d1Id,
                description = "قماش بروكار كحلي فاخر مع تطريز زواق ذهبي يدوي",
                featuredOnHome = true,
                createdAt = now - 5 * dayMs,
                isSample = true
            )
        )
        repository.saveCatalogModel(
            CatalogModelEntity(
                title = "بدلة رجالية كحلية مقلّمة",
                category = "SUIT",
                designId = d2Id,
                description = "صوف إيطالي مقلّم بقصّة عصرية مزدوجة الأزرار",
                featuredOnHome = true,
                createdAt = now - 3 * dayMs,
                isSample = true
            )
        )
    }
}
